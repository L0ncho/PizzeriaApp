package cl.duoc.pmy2201.pizzeria.model

import cl.duoc.pmy2201.pizzeria.util.RANGO_CANTIDAD_PIZZAS
import cl.duoc.pmy2201.pizzeria.util.esCantidadValida
import java.time.LocalDate

/**
 * Pedido de un cliente, con una o más líneas. No se modifica después de creado: cada cambio crea una copia con
 * [copiar] o [cambiarEstado], para que el repositorio publique una lista distinta y su `StateFlow` emita.
 *
 * @property idPedido Identificador: correlativo desde 1 al registrarlo, o desde [ID_INICIAL_COMBINADOS] si es combinado.
 * @property cliente Cliente que hace el pedido.
 * @property items Líneas del pedido.
 * @property notas Notas del pedido, o null si no tiene.
 * @property repartidor Repartidor asignado al pasar a En camino, o null antes de eso. Se conserva al entregarse
 * como registro de quién lo entregó; su disponibilidad vigente está en el repositorio de repartidores.
 * @property fecha Fecha del pedido.
 * @property direccionEntrega Dirección de entrega de este pedido, que puede ser distinta de la del [cliente].
 * @property estado Estado actual.
 * @property historial Estados por los que pasó, en orden y con su momento; parte con el [estado] inicial.
 */
class Pedido(
    val idPedido: Int,
    val cliente: Cliente,
    val items: List<ItemPedido>,
    val notas: String?,
    val repartidor: Repartidor? = null,
    val fecha: LocalDate = LocalDate.now(),
    val direccionEntrega: String = cliente.direccion,
    val estado: EstadoPedido = EstadoPedido.RECEPCIONADO,
    val historial: List<CambioEstado> = listOf(CambioEstado(estado = estado, momento = System.currentTimeMillis()))
) {

    /**
     * Las [notas] sin espacios en los extremos, o "Sin notas" si no hay. El texto está aquí y no en
     * `strings.xml` porque `:data` no puede usar recursos de Android.
     */
    val notasParaMostrar: String
        get() = notas?.trim()?.takeIf { texto: String -> texto.isNotEmpty() } ?: "Sin notas"

    /** Retorna la suma de las cantidades de todos los [items]. */
    fun cantidadPizzas(): Int = items.sumOf { item: ItemPedido -> item.cantidad }

    /** Retorna los totales del pedido con sus [items] y su [fecha] (ver [calcularTotales]). */
    fun calcularTotal(): TotalesPedido {
        return calcularTotales(items = items, fecha = fecha)
    }

    /** Retorna el cliente, para escribir `val (cliente, items, total) = pedido`. */
    operator fun component1(): Cliente = cliente

    /** Retorna los [items] (ver [component1]). */
    operator fun component2(): List<ItemPedido> = items

    /** Retorna el total a pagar, con descuentos (ver [component1]). */
    operator fun component3(): Double = calcularTotal().total

    /**
     * Combina este pedido con [otro] en un pedido nuevo, sin modificar los originales. El nuevo tiene un id propio
     * desde [ID_INICIAL_COMBINADOS], el cliente, la fecha y la dirección de este pedido, sin repartidor y en
     * Recepcionado. Un mismo producto con el mismo tamaño queda en una sola línea con las cantidades sumadas,
     * y las notas se unen con `" / "`.
     *
     * @throws IllegalArgumentException si los pedidos tienen clientes distintos, fechas distintas o direcciones
     * de entrega distintas (sin considerar mayúsculas ni espacios en los extremos), o si alguna pizza o el total
     * queda fuera de [RANGO_CANTIDAD_PIZZAS]: es el mismo límite del registro, para que combinar no lo evite.
     */
    operator fun plus(otro: Pedido): Pedido {
        require(cliente == otro.cliente) {
            "No se pueden combinar los pedidos $idPedido y ${otro.idPedido}: pertenecen a clientes distintos."
        }
        require(fecha == otro.fecha) { "No se pueden combinar los pedidos $idPedido y ${otro.idPedido}: son de fechas distintas." }
        require(direccionEntrega.trim().equals(otro.direccionEntrega.trim(), ignoreCase = true)) {
            "No se pueden combinar los pedidos $idPedido y ${otro.idPedido}: tienen direcciones de entrega distintas."
        }
        val cantidadesPorProducto: Map<Pair<Producto, TamanoPizza>, Int> = (items + otro.items)
            .groupingBy { item: ItemPedido -> Pair(item.producto, item.tamano) }
            .fold(0) { acumulado: Int, item: ItemPedido -> acumulado + item.cantidad }
        require(cantidadesPorProducto.values.all { cantidad: Int -> esCantidadValida(cantidad) }) {
            "No se pueden combinar los pedidos $idPedido y ${otro.idPedido}: " +
                "alguna pizza superaría el máximo de ${RANGO_CANTIDAD_PIZZAS.last} unidades."
        }
        require(esCantidadValida(cantidadesPorProducto.values.sum())) {
            "No se pueden combinar los pedidos $idPedido y ${otro.idPedido}: " +
                "el total superaría el máximo de ${RANGO_CANTIDAD_PIZZAS.last} pizzas."
        }
        val itemsCombinados: List<ItemPedido> =
            cantidadesPorProducto.map { entrada: Map.Entry<Pair<Producto, TamanoPizza>, Int> ->
                ItemPedido(producto = entrada.key.first, cantidad = entrada.value, tamano = entrada.key.second)
            }
        val notasCombinadas: String? = listOfNotNull(notas, otro.notas)
            .joinToString(" / ")
            .takeIf { texto: String -> texto.isNotEmpty() }
        return Pedido(
            idPedido = siguienteIdCombinado++,
            cliente = cliente,
            items = itemsCombinados,
            notas = notasCombinadas,
            repartidor = null,
            fecha = fecha,
            direccionEntrega = direccionEntrega
        )
    }

    /** Retorna el estado que sigue al actual, o null si el pedido ya fue entregado o cancelado. */
    fun siguienteEstado(): EstadoPedido? = when (estado) {
        EstadoPedido.RECEPCIONADO -> EstadoPedido.EN_PREPARACION
        EstadoPedido.EN_PREPARACION -> EstadoPedido.EN_CAMINO
        EstadoPedido.EN_CAMINO -> EstadoPedido.ENTREGADO
        EstadoPedido.ENTREGADO,
        EstadoPedido.CANCELADO_EN_RECEPCION,
        EstadoPedido.CANCELADO_EN_PREPARACION -> null
    }

    /**
     * Retorna el estado al que pasa el pedido si se cancela ahora, o null si ya no se puede cancelar.
     * Solo se cancela en Recepcionado o En preparación; desde En camino ya no.
     */
    fun estadoCancelacion(): EstadoPedido? = when (estado) {
        EstadoPedido.RECEPCIONADO -> EstadoPedido.CANCELADO_EN_RECEPCION
        EstadoPedido.EN_PREPARACION -> EstadoPedido.CANCELADO_EN_PREPARACION
        EstadoPedido.EN_CAMINO,
        EstadoPedido.ENTREGADO,
        EstadoPedido.CANCELADO_EN_RECEPCION,
        EstadoPedido.CANCELADO_EN_PREPARACION -> null
    }

    /**
     * Retorna una copia con los valores indicados. No valida la transición ni agrega al historial: para cambiar
     * de estado se usa [cambiarEstado].
     */
    fun copiar(
        estado: EstadoPedido = this.estado,
        repartidor: Repartidor? = this.repartidor,
        cliente: Cliente = this.cliente,
        historial: List<CambioEstado> = this.historial
    ): Pedido = Pedido(
        idPedido = idPedido,
        cliente = cliente,
        items = items,
        notas = notas,
        repartidor = repartidor,
        fecha = fecha,
        direccionEntrega = direccionEntrega,
        estado = estado,
        historial = historial
    )

    /**
     * Retorna una copia en [estado], con [repartidor], y agrega el cambio al [historial] con su [momento].
     * No valida la transición: eso lo hace `PedidoService`.
     */
    fun cambiarEstado(estado: EstadoPedido, momento: Long, repartidor: Repartidor? = this.repartidor): Pedido = copiar(
        estado = estado,
        repartidor = repartidor,
        historial = historial + CambioEstado(estado = estado, momento = momento)
    )

    companion object {
        /**
         * Primer id de los pedidos combinados. Es mayor que la capacidad diaria de pedidos, para que nunca
         * coincida con el de un pedido registrado.
         */
        const val ID_INICIAL_COMBINADOS: Int = 1001

        private var siguienteIdCombinado: Int = ID_INICIAL_COMBINADOS
    }
}
