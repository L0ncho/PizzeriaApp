package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.util.RANGO_CANTIDAD_PIZZAS
import cl.duoc.pmy2201.pizzeria.util.esCantidadValida

/**
 * Registra los pedidos del día y los hace avanzar o los cancela: verifica, descuenta y devuelve ingredientes,
 * asigna y libera repartidores, y crea cada pedido con idPedido autoincremental, partiendo en 1.
 * No guarda datos propios: los pedidos se guardan y se leen en [pedidoRepository].
 *
 * El `repartidor` guardado en un pedido es una foto de quién lo lleva o lo entregó; su disponibilidad vigente
 * se lee del repositorio de repartidores, no del pedido.
 *
 * [registrarPedido], [avanzarEstado] y [cancelar] son `@Synchronized` porque leen y escriben pedidos, inventario
 * y repartidores en varios pasos, y más adelante un servicio de Android cambiará estados desde segundo plano
 * mientras el operador usa la app. Así ninguna de estas operaciones ve ni deja un estado a medias.
 */
class PedidoService(
    private val inventarioService: InventarioService,
    private val asignacionRepartidorService: AsignacionRepartidorService,
    private val pedidoRepository: PedidoRepository
) {

    /**
     * Registra un pedido con los [items] del [cliente], para entregar en [direccionEntrega]
     * (por defecto, la dirección del cliente):
     * - [ResultadoRegistro.SinCapacidad] si ya se alcanzó [CAPACIDAD_PEDIDOS_DIA]; no se modifica nada.
     * - [ResultadoRegistro.Rechazado] si faltan ingredientes; no se modifica el inventario.
     * - [ResultadoRegistro.Registrado] si hay ingredientes: descuenta las cantidades acumuladas de todos
     *   los items en una sola operación, crea el pedido en [EstadoPedido.RECEPCIONADO] y sin repartidor
     *   (se asigna al pasar a En camino, ver [avanzarEstado]) y lo guarda en el repositorio.
     *   Su idPedido es la cantidad de pedidos ya guardados + 1.
     *
     * La capacidad se comprueba antes de guardar, porque el repositorio lanza una excepción si ya no caben pedidos.
     * Los pedidos cancelados siguen guardados, así que también cuentan para la capacidad.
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
        val cantidadPedidos: Int = pedidoRepository.pedidos.value.size
        if (cantidadPedidos >= CAPACIDAD_PEDIDOS_DIA) return ResultadoRegistro.SinCapacidad

        return when (val verificacion: ResultadoVerificacion = inventarioService.verificar(items)) {
            is ResultadoVerificacion.Insuficiente -> ResultadoRegistro.Rechazado(resultado = verificacion)
            ResultadoVerificacion.Disponible -> {
                inventarioService.prepararLote(items)
                val pedido: Pedido = Pedido(
                    idPedido = cantidadPedidos + 1,
                    cliente = cliente,
                    items = items,
                    notas = notas,
                    direccionEntrega = direccionEntrega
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
                pedido.copiar(estado = siguiente, repartidor = repartidor)
            }
            EstadoPedido.ENTREGADO -> {
                val repartidor: Repartidor = pedido.repartidor ?: return ResultadoCambioEstado.NoPermitido
                val entregado: Pedido = repartidor.entregarPedido(pedido) ?: return ResultadoCambioEstado.NoPermitido
                pedidoRepository.reemplazar(entregado)
                asignacionRepartidorService.liberar(idRepartidor = repartidor.id)
                return ResultadoCambioEstado.Actualizado(pedido = entregado)
            }
            else -> pedido.copiar(estado = siguiente)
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
     * El pedido cancelado reemplaza al anterior en el repositorio, por lo que sigue contando para
     * [CAPACIDAD_PEDIDOS_DIA], y se retorna en [ResultadoCambioEstado.Actualizado].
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
        val cancelado: Pedido = pedido.copiar(estado = cancelacion)
        pedidoRepository.reemplazar(cancelado)
        return ResultadoCambioEstado.Actualizado(pedido = cancelado)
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

    companion object {
        const val CAPACIDAD_PEDIDOS_DIA: Int = 100
    }
}
