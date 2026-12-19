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
 * Registra los pedidos del día, los hace avanzar, los cancela, los elimina y los lista: verifica, descuenta y
 * devuelve ingredientes, asigna y libera repartidores, y crea cada pedido con idPedido autoincremental, partiendo en 1.
 * No guarda datos propios: los pedidos se guardan y se leen en [pedidoRepository].
 * Cada cambio de estado se agrega al historial del pedido con la hora de [reloj], en milisegundos.
 *
 * El `repartidor` guardado en un pedido es una foto de quién lo lleva o lo entregó; su disponibilidad vigente
 * se lee del repositorio de repartidores, no del pedido.
 *
 * [registrarPedido], [avanzarEstado], [cancelar] y [eliminar] son `@Synchronized` porque leen y escriben pedidos,
 * inventario y repartidores en varios pasos, y un servicio de Android cambia estados desde segundo plano
 * mientras el operador usa la app. Así ninguna de estas operaciones ve ni deja un estado a medias.
 */
class PedidoService(
    private val inventarioService: InventarioService,
    private val asignacionRepartidorService: AsignacionRepartidorService,
    private val pedidoRepository: PedidoRepository,
    private val reloj: () -> Long
) {

    /**
     * Registra un pedido con los [items] del [cliente], para entregar en [direccionEntrega]
     * (por defecto, la dirección del cliente):
     * - [ResultadoRegistro.SinCapacidad] si ya se alcanzó [CAPACIDAD_PEDIDOS_DIA]; no se modifica nada.
     * - [ResultadoRegistro.Rechazado] si faltan ingredientes; no se modifica el inventario.
     * - [ResultadoRegistro.Registrado] si hay ingredientes: descuenta las cantidades acumuladas de todos
     *   los items en una sola operación, crea el pedido en [EstadoPedido.RECEPCIONADO] y sin repartidor
     *   (se asigna al pasar a En camino, ver [avanzarEstado]), con Recepcionado en su historial, y lo guarda
     *   en el repositorio. Su idPedido es [PedidoRepository.totalRegistrados] + 1, así nunca repite el de
     *   un pedido eliminado.
     *
     * La capacidad se comprueba antes de guardar, porque el repositorio lanza una excepción si ya no caben pedidos.
     * Se cuenta con [PedidoRepository.totalRegistrados]: los pedidos cancelados y los eliminados también cuentan.
     * Es `@Synchronized` por lo explicado en el KDoc de la clase.
     *
     * @throws IllegalArgumentException si la cantidad de algún item, o la suma de todas, queda fuera de
     * [RANGO_CANTIDAD_PIZZAS] (ver [esCantidadValida]). Se comprueba antes que la capacidad y el stock,
     * por lo que no se modifica nada. Así el límite se cumple aunque quien llame no lo haya validado.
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
     * Avanza el pedido con id [idPedido] a su siguiente estado (ver [Pedido.siguienteEstado]):
     * - [ResultadoCambioEstado.NoEncontrado] si no existe y [ResultadoCambioEstado.NoPermitido] si ya fue
     *   entregado o cancelado.
     * - Hacia En camino: le asigna el repartidor disponible más cercano. Si no hay ninguno, retorna
     *   [ResultadoCambioEstado.SinRepartidor] sin cambiar nada, y el pedido queda esperando repartidor.
     * - Hacia Entregado: su repartidor lo entrega (ver [Repartidor.entregarPedido]) y vuelve a quedar disponible.
     *   El pedido conserva su repartidor, para que quede registro de quién lo entregó. Si el repartidor
     *   no puede entregarlo, retorna [ResultadoCambioEstado.NoPermitido].
     * - En los demás casos solo cambia el estado.
     *
     * Cada avance agrega el estado nuevo al historial del pedido; si no avanza, el historial no cambia.
     * El pedido nuevo reemplaza al anterior en el repositorio y se retorna en [ResultadoCambioEstado.Actualizado].
     * Es `@Synchronized` por lo explicado en el KDoc de la clase.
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
     * Cancela el pedido con id [idPedido] (ver [Pedido.estadoCancelacion]):
     * - [ResultadoCambioEstado.NoEncontrado] si no existe y [ResultadoCambioEstado.NoPermitido] si ya está
     *   En camino, entregado o cancelado.
     * - En Recepcionado pasa a Cancelado en recepción y primero devuelve sus ingredientes al inventario,
     *   porque todavía no se usaron.
     * - En En preparación pasa a Cancelado en preparación y los ingredientes no vuelven, porque ya se usaron.
     *
     * La cancelación se agrega al historial del pedido. El pedido cancelado reemplaza al anterior en el repositorio,
     * por lo que sigue contando para [CAPACIDAD_PEDIDOS_DIA], y se retorna en [ResultadoCambioEstado.Actualizado].
     * Es `@Synchronized` por lo explicado en el KDoc de la clase.
     *
     * @throws IllegalArgumentException o [ArithmeticException] si no se pueden devolver los ingredientes
     * (ver [InventarioService.devolver]); en ese caso no se modifica nada.
     */
    @Synchronized
    fun cancelar(idPedido: Int): ResultadoCambioEstado {
        val pedido: Pedido = buscarPorId(idPedido) ?: return ResultadoCambioEstado.NoEncontrado
        val cancelacion: EstadoPedido = pedido.estadoCancelacion() ?: return ResultadoCambioEstado.NoPermitido

        if (cancelacion == EstadoPedido.CANCELADO_EN_RECEPCION) {
            inventarioService.devolver(pedido.items)
        }
        val cancelado: Pedido = pedido.cambiarEstado(estado = cancelacion, momento = reloj())
        pedidoRepository.reemplazar(cancelado)
        return ResultadoCambioEstado.Actualizado(pedido = cancelado)
    }

    /**
     * Elimina el pedido con id [idPedido]: [ResultadoEliminacionPedido.NoEncontrado] si no existe,
     * [ResultadoEliminacionPedido.EnCurso] si todavía está en curso (ver [EstadoPedido.enCurso]) y, si fue
     * entregado o cancelado, lo quita del repositorio y retorna [ResultadoEliminacionPedido.Eliminado].
     * No toca el inventario ni los repartidores. El pedido eliminado sigue contando para [CAPACIDAD_PEDIDOS_DIA]
     * y su id no se reutiliza (ver [registrarPedido]).
     * Es `@Synchronized` por lo explicado en el KDoc de la clase.
     */
    @Synchronized
    fun eliminar(idPedido: Int): ResultadoEliminacionPedido {
        val pedido: Pedido = buscarPorId(idPedido) ?: return ResultadoEliminacionPedido.NoEncontrado
        if (pedido.estado.enCurso) return ResultadoEliminacionPedido.EnCurso

        pedidoRepository.eliminar(idPedido)
        return ResultadoEliminacionPedido.Eliminado
    }

    /**
     * Retorna los pedidos que pasan el [filtro] y cuyo cliente tiene un nombre o teléfono que contiene [busqueda]
     * (sin distinguir mayúsculas ni espacios, ver [normalizarBusqueda]), en orden de registro.
     * Una búsqueda vacía incluye todos los pedidos.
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
     * Retorna los pedidos cuyo cliente tiene el [correo] indicado, sin distinguir mayúsculas ni espacios en los
     * extremos (ver [Cuenta.normalizarCorreo]), del más reciente al más antiguo. Un correo vacío no coincide con nadie.
     */
    fun pedidosDelCorreo(correo: String): List<Pedido> {
        val buscado: String = Cuenta.normalizarCorreo(correo)
        if (buscado.isEmpty()) return emptyList()
        return pedidoRepository.pedidos.value.filter { pedido: Pedido ->
            pedido.cliente.correo?.let { correoCliente: String -> Cuenta.normalizarCorreo(correoCliente) } == buscado
        }.reversed()
    }

    /** Devuelve los pedidos registrados en el día como arreglo, en orden de registro. */
    fun pedidosDelDia(): Array<Pedido> = pedidoRepository.pedidos.value.toTypedArray()

    /** Devuelve el pedido con el [id] indicado, o null si no existe. */
    fun buscarPorId(id: Int): Pedido? = pedidosDelDia().find { pedido: Pedido -> pedido.idPedido == id }

    /**
     * Devuelve el pedido [EstadoPedido.EN_CAMINO] que lleva el repartidor con id [idRepartidor], o null si no lleva
     * ninguno. Se busca en los pedidos y no en el repartidor, porque el repartidor no guarda qué pedido lleva;
     * un pedido entregado conserva su repartidor, pero ya no cuenta como en reparto.
     */
    fun pedidoEnRepartoDe(idRepartidor: Int): Pedido? = pedidosDelDia().find { pedido: Pedido ->
        pedido.estado == EstadoPedido.EN_CAMINO && pedido.repartidor?.id == idRepartidor
    }

    /**
     * Devuelve los pedidos en [EstadoPedido.RECEPCIONADO] cuyo último cambio del historial ocurrió hace más de
     * [minutos] respecto de [ahora] (en milisegundos). Justo en el límite todavía no cuentan.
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
        const val CAPACIDAD_PEDIDOS_DIA: Int = 100

        private const val MILLIS_POR_MINUTO: Long = 60_000L

        private val ESTADOS_CANCELADOS: Set<EstadoPedido> =
            setOf(EstadoPedido.CANCELADO_EN_RECEPCION, EstadoPedido.CANCELADO_EN_PREPARACION)
    }
}
