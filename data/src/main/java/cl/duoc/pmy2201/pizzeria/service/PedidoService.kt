package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.model.CambioEstado
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.util.RANGO_CANTIDAD_PIZZAS
import cl.duoc.pmy2201.pizzeria.util.esCantidadValida
import cl.duoc.pmy2201.pizzeria.util.normalizarBusqueda

/**
 * Reglas de los pedidos del día: los registra, avanza, cancela, elimina y lista, descontando o devolviendo
 * ingredientes y asignando o liberando repartidores. Cada cambio de estado se agrega al historial con la hora
 * de [reloj], en milisegundos.
 *
 * Las operaciones que cambian datos son `@Synchronized` porque leen y escriben pedidos, inventario y repartidores
 * en varios pasos, y `EntregaService` cambia estados en segundo plano mientras el operador usa la app; así
 * ninguna ve ni deja un estado a medias.
 */
class PedidoService(
    private val inventarioService: InventarioService,
    private val asignacionRepartidorService: AsignacionRepartidorService,
    private val pedidoRepository: PedidoRepository,
    private val reloj: () -> Long
) {

    /**
     * Registra un pedido del [cliente] con [items], para entregar en [direccionEntrega]:
     * - [ResultadoRegistro.SinCapacidad] si ya se alcanzó [CAPACIDAD_PEDIDOS_DIA]; no cambia nada.
     * - [ResultadoRegistro.Rechazado] si faltan ingredientes; no cambia nada.
     * - [ResultadoRegistro.Registrado] si no: descuenta los ingredientes y guarda el pedido en Recepcionado,
     *   sin repartidor (se asigna al pasar a En camino). Su id es [PedidoRepository.totalRegistrados] + 1,
     *   así nunca repite el de un pedido eliminado.
     *
     * @throws IllegalArgumentException si alguna cantidad o el total queda fuera de [RANGO_CANTIDAD_PIZZAS];
     * se revisa antes que todo lo demás, para que el límite se cumpla aunque quien llame no lo haya validado.
     */
    @Synchronized
    fun registrarPedido(
        cliente: Cliente,
        items: List<ItemPedido>,
        notas: String?,
        direccionEntrega: String = cliente.direccion
    ): ResultadoRegistro {
        require(items.all { item: ItemPedido -> esCantidadValida(item.cantidad) }) {
            "No se puede registrar el pedido: alguna pizza supera el máximo de ${RANGO_CANTIDAD_PIZZAS.last} unidades."
        }
        require(esCantidadValida(items.sumOf { item: ItemPedido -> item.cantidad })) {
            "No se puede registrar el pedido: el total supera el máximo de ${RANGO_CANTIDAD_PIZZAS.last} pizzas."
        }
        val registrados: Int = pedidoRepository.totalRegistrados
        if (registrados >= CAPACIDAD_PEDIDOS_DIA) return ResultadoRegistro.SinCapacidad

        return when (val verificacion: ResultadoVerificacion = inventarioService.verificar(items)) {
            is ResultadoVerificacion.Insuficiente -> ResultadoRegistro.Rechazado(resultado = verificacion)
            ResultadoVerificacion.Disponible -> {
                inventarioService.prepararLote(items)
                val pedido: Pedido = Pedido(
                    idPedido = registrados + 1,
                    cliente = cliente,
                    items = items,
                    notas = notas,
                    direccionEntrega = direccionEntrega,
                    estado = EstadoPedido.RECEPCIONADO,
                    historial = listOf(CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = reloj()))
                )
                pedidoRepository.agregar(pedido)
                ResultadoRegistro.Registrado(pedido = pedido)
            }
        }
    }

    /**
     * Avanza el pedido con [idPedido] a su siguiente estado y retorna [ResultadoCambioEstado.Actualizado]:
     * - [ResultadoCambioEstado.NoEncontrado] si no existe y [ResultadoCambioEstado.NoPermitido] si ya fue
     *   entregado o cancelado.
     * - Hacia En camino le asigna el repartidor disponible más cercano; si no hay, retorna
     *   [ResultadoCambioEstado.SinRepartidor] sin cambiar nada.
     * - Hacia Entregado, su repartidor lo entrega (ver [Repartidor.entregarPedido]) y vuelve a quedar disponible.
     */
    @Synchronized
    fun avanzarEstado(idPedido: Int): ResultadoCambioEstado {
        val pedido: Pedido = buscarPorId(idPedido) ?: return ResultadoCambioEstado.NoEncontrado
        val siguiente: EstadoPedido = pedido.siguienteEstado() ?: return ResultadoCambioEstado.NoPermitido

        val actualizado: Pedido = when (siguiente) {
            EstadoPedido.EN_CAMINO -> {
                val repartidor: Repartidor = asignacionRepartidorService.asignar()
                    ?: return ResultadoCambioEstado.SinRepartidor
                pedido.cambiarEstado(estado = siguiente, momento = reloj(), repartidor = repartidor)
            }
            EstadoPedido.ENTREGADO -> {
                val repartidor: Repartidor = pedido.repartidor ?: return ResultadoCambioEstado.NoPermitido
                val entregado: Pedido = repartidor.entregarPedido(pedido) ?: return ResultadoCambioEstado.NoPermitido
                val conHistorial: Pedido = entregado.copiar(
                    historial = entregado.historial + CambioEstado(estado = entregado.estado, momento = reloj())
                )
                pedidoRepository.reemplazar(conHistorial)
                asignacionRepartidorService.liberar(idRepartidor = repartidor.id)
                return ResultadoCambioEstado.Actualizado(pedido = conHistorial)
            }
            else -> pedido.cambiarEstado(estado = siguiente, momento = reloj())
        }

        pedidoRepository.reemplazar(actualizado)
        return ResultadoCambioEstado.Actualizado(pedido = actualizado)
    }

    /**
     * Cancela el pedido con [idPedido] y retorna [ResultadoCambioEstado.Actualizado]; sigue contando para
     * [CAPACIDAD_PEDIDOS_DIA].
     * - [ResultadoCambioEstado.NoEncontrado] si no existe y [ResultadoCambioEstado.NoPermitido] si ya está
     *   En camino, entregado o cancelado.
     * - En Recepcionado devuelve los ingredientes al inventario, porque todavía no se usaron.
     * - En En preparación los ingredientes no vuelven, porque ya se usaron.
     *
     * Primero guarda el pedido cancelado y después devuelve los ingredientes: si [PedidoRepository.reemplazar]
     * lanza una excepción, se propaga sin haber tocado el inventario.
     *
     * @throws IllegalArgumentException o [ArithmeticException] si no se pueden devolver los ingredientes
     * (ver [InventarioService.devolver]); el pedido vuelve a su estado anterior, así no cambia nada.
     */
    @Synchronized
    fun cancelar(idPedido: Int): ResultadoCambioEstado {
        val pedido: Pedido = buscarPorId(idPedido) ?: return ResultadoCambioEstado.NoEncontrado
        val cancelacion: EstadoPedido = pedido.estadoCancelacion() ?: return ResultadoCambioEstado.NoPermitido

        val cancelado: Pedido = pedido.cambiarEstado(estado = cancelacion, momento = reloj())
        pedidoRepository.reemplazar(cancelado)
        if (cancelacion == EstadoPedido.CANCELADO_EN_RECEPCION) {
            try {
                inventarioService.devolver(pedido.items)
            } catch (excepcion: RuntimeException) {
                pedidoRepository.reemplazar(pedido)
                throw excepcion
            }
        }
        return ResultadoCambioEstado.Actualizado(pedido = cancelado)
    }

    /**
     * Elimina el pedido con [idPedido] si fue entregado o cancelado: retorna [ResultadoEliminacionPedido.NoEncontrado]
     * si no existe y [ResultadoEliminacionPedido.EnCurso] si sigue en curso. No toca el inventario ni los
     * repartidores. El pedido eliminado sigue contando para [CAPACIDAD_PEDIDOS_DIA] y su id no se reutiliza.
     */
    @Synchronized
    fun eliminar(idPedido: Int): ResultadoEliminacionPedido {
        val pedido: Pedido = buscarPorId(idPedido) ?: return ResultadoEliminacionPedido.NoEncontrado
        if (pedido.estado.enCurso) return ResultadoEliminacionPedido.EnCurso

        pedidoRepository.eliminar(idPedido)
        return ResultadoEliminacionPedido.Eliminado
    }

    /**
     * Retorna, en orden de registro, los pedidos que pasan el [filtro] y cuyo cliente tiene un nombre o teléfono
     * que contiene [busqueda], sin distinguir mayúsculas ni espacios. Una búsqueda vacía incluye todos.
     */
    fun listar(filtro: FiltroPedidos, busqueda: String): List<Pedido> {
        val buscado: String = normalizarBusqueda(busqueda)
        return pedidoRepository.pedidos.value.filter { pedido: Pedido ->
            val pasaFiltro: Boolean = when (filtro) {
                FiltroPedidos.TODOS -> true
                FiltroPedidos.EN_CURSO -> pedido.estado.enCurso
                FiltroPedidos.ENTREGADOS -> pedido.estado == EstadoPedido.ENTREGADO
                FiltroPedidos.CANCELADOS -> pedido.estado in ESTADOS_CANCELADOS
            }
            val coincide: Boolean = buscado.isEmpty() ||
                normalizarBusqueda(pedido.cliente.nombre).contains(buscado) ||
                normalizarBusqueda(pedido.cliente.telefono).contains(buscado)
            pasaFiltro && coincide
        }
    }

    /**
     * Retorna los pedidos del cliente con [correo] (ver [Cuenta.normalizarCorreo]), del más reciente al más
     * antiguo; son los que ve el cliente en Mis pedidos. Un correo vacío no coincide con nadie.
     */
    fun pedidosDelCorreo(correo: String): List<Pedido> {
        val buscado: String = Cuenta.normalizarCorreo(correo)
        if (buscado.isEmpty()) return emptyList()
        return pedidoRepository.pedidos.value.filter { pedido: Pedido ->
            pedido.cliente.correo?.let { correoCliente: String -> Cuenta.normalizarCorreo(correoCliente) } == buscado
        }.reversed()
    }

    /** Retorna los pedidos del día, sin los eliminados, en orden de registro. */
    fun pedidosDelDia(): Array<Pedido> = pedidoRepository.pedidos.value.toTypedArray()

    /** Retorna el pedido con [id], o null si no existe. */
    fun buscarPorId(id: Int): Pedido? = pedidosDelDia().find { pedido: Pedido -> pedido.idPedido == id }

    /**
     * Retorna el pedido En camino que lleva el repartidor con [idRepartidor], o null si no lleva ninguno.
     * Se busca en los pedidos porque el repartidor no guarda qué pedido lleva.
     */
    fun pedidoEnRepartoDe(idRepartidor: Int): Pedido? = pedidosDelDia().find { pedido: Pedido ->
        pedido.estado == EstadoPedido.EN_CAMINO && pedido.repartidor?.id == idRepartidor
    }

    /**
     * Retorna los pedidos que llevan más de [minutos] en Recepcionado, contados desde su último cambio de estado
     * hasta [ahora] (en milisegundos). Justo en el límite todavía no cuentan.
     */
    fun pedidosEsperandoPreparacion(ahora: Long, minutos: Int): List<Pedido> {
        val limiteMillis: Long = minutos * MILLIS_POR_MINUTO
        return pedidoRepository.pedidos.value.filter { pedido: Pedido ->
            val ultimoCambio: CambioEstado? = pedido.historial.lastOrNull()
            pedido.estado == EstadoPedido.RECEPCIONADO &&
                ultimoCambio != null &&
                ahora - ultimoCambio.momento > limiteMillis
        }
    }

    companion object {
        /** Máximo de pedidos por día; los cancelados y los eliminados también cuentan. */
        const val CAPACIDAD_PEDIDOS_DIA: Int = 100

        private const val MILLIS_POR_MINUTO: Long = 60_000L

        private val ESTADOS_CANCELADOS: Set<EstadoPedido> =
            setOf(EstadoPedido.CANCELADO_EN_RECEPCION, EstadoPedido.CANCELADO_EN_PREPARACION)
    }
}
