package cl.duoc.pmy2201.pizzeria.model

import cl.duoc.pmy2201.pizzeria.util.RANGO_CANTIDAD_PIZZAS
import cl.duoc.pmy2201.pizzeria.util.esCantidadValida
import java.time.LocalDate

/**
 * Pedido de un cliente, con uno o más productos.
 *
 * @property idPedido Identificador autoincremental del pedido.
 * @property cliente Cliente que realiza el pedido.
 * @property items Productos solicitados, cada uno con su cantidad.
 * @property notas Notas opcionales del pedido.
 * @property repartidor Repartidor asignado, o null si no hay ninguno disponible.
 * @property fecha Fecha del pedido; por defecto, el día actual.
 * @property direccionEntrega Dirección donde se entrega este pedido; por defecto, la dirección del [cliente].
 * Es propia de cada pedido para que un cliente registrado pueda pedir a otra dirección sin cambiar la suya.
 * @property estado Estado actual del pedido; por defecto, [EstadoPedido.RECEPCIONADO].
 * @property historial Estados por los que pasó el pedido, en orden y con su momento; por defecto, solo el
 * [estado] inicial con la hora actual.
 *
 * El pedido no se modifica después de creado: cada cambio de [estado] o [repartidor] crea una copia con [copiar]
 * o [cambiarEstado].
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
     * Las [notas] sin espacios en los extremos, o "Sin notas" si son null o quedan vacías.
     * El texto está aquí y no en strings.xml porque `:data` no puede usar recursos de Android.
     */
    val notasParaMostrar: String
        get() = notas?.trim()?.takeIf { texto: String -> texto.isNotEmpty() } ?: "Sin notas"

    /** Retorna la cantidad total de pizzas del pedido: la suma de las cantidades de todos sus [items]. */
    fun cantidadPizzas(): Int = items.sumOf { item: ItemPedido -> item.cantidad }

    /**
     * Calcula los totales del pedido con sus [items] y su [fecha] (ver [calcularTotales]).
     */
    fun calcularTotal(): TotalesPedido {
        return calcularTotales(items = items, fecha = fecha)
    }

    /**
     * Funciones de desestructuración: permiten escribir `val (cliente, productos, total) = pedido`.
     * [component1] retorna el cliente, [component2] los items y [component3] el total final de [calcularTotal].
     */
    operator fun component1(): Cliente = cliente

    /** Retorna los [items] del pedido (ver [component1]). */
    operator fun component2(): List<ItemPedido> = items

    /** Retorna el total final del pedido, con descuentos, según [calcularTotal] (ver [component1]). */
    operator fun component3(): Double = calcularTotal().total

    /**
     * Combina este pedido con [otro] del mismo cliente usando el operador `+`.
     * El nuevo pedido recibe un identificador propio desde [ID_INICIAL_COMBINADOS], usa el [cliente], la [fecha]
     * y la [direccionEntrega] de este pedido, no tiene repartidor
     * y parte en estado [EstadoPedido.RECEPCIONADO] (Recepcionado).
     * Los items se suman; si un producto (según `==`) está en ambos con el mismo tamaño, queda una sola línea
     * con la cantidad sumada. El mismo producto en tamaños distintos queda en líneas separadas.
     * Las notas que no son null se unen con " / ". El total se recalcula con [calcularTotal], incluidos los descuentos.
     * No modifica los pedidos originales.
     *
     * @throws IllegalArgumentException si los clientes de ambos pedidos no son iguales (`==`).
     * @throws IllegalArgumentException si los pedidos tienen fechas distintas.
     * @throws IllegalArgumentException si los pedidos tienen direcciones de entrega distintas
     * (sin considerar espacios en los extremos ni mayúsculas).
     * @throws IllegalArgumentException si, al sumar, alguna pizza o el total del pedido combinado queda fuera de
     * [RANGO_CANTIDAD_PIZZAS] (ver [esCantidadValida]). Es el mismo límite que se aplica al registrar un pedido,
     * para que combinar no sea una forma de pasarlo.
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

    /**
     * Retorna el estado que sigue al actual (Recepcionado → En preparación → En camino → Entregado),
     * o null si el pedido ya fue entregado o cancelado.
     */
    fun siguienteEstado(): EstadoPedido? = when (estado) {
        EstadoPedido.RECEPCIONADO -> EstadoPedido.EN_PREPARACION
        EstadoPedido.EN_PREPARACION -> EstadoPedido.EN_CAMINO
        EstadoPedido.EN_CAMINO -> EstadoPedido.ENTREGADO
        EstadoPedido.ENTREGADO,
        EstadoPedido.CANCELADO_EN_RECEPCION,
        EstadoPedido.CANCELADO_EN_PREPARACION -> null
    }

    /**
     * Retorna el estado al que pasa el pedido si se cancela ahora, o null si en su estado actual
     * ya no se puede cancelar. Solo se cancela en Recepcionado o en En preparación.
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
     * Retorna un pedido nuevo con el mismo [idPedido], [items], [notas], [fecha] y [direccionEntrega],
     * y con el [estado], el [repartidor], el [cliente] y el [historial] indicados. No modifica este pedido.
     * No valida la transición de estado ni agrega al historial: para un cambio de estado usar [cambiarEstado].
     * Se crea una copia en vez de modificar el pedido para que el repositorio publique una lista distinta
     * y su `StateFlow` emita.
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
     * Retorna una copia en [estado], con el [repartidor] indicado, y agrega al [historial] el cambio con su [momento].
     * No modifica este pedido ni valida la transición: eso lo hacen los servicios.
     */
    fun cambiarEstado(estado: EstadoPedido, momento: Long, repartidor: Repartidor? = this.repartidor): Pedido = copiar(
        estado = estado,
        repartidor = repartidor,
        historial = historial + CambioEstado(estado = estado, momento = momento)
    )

    companion object {
        /**
         * Primer identificador de los pedidos combinados. Es mayor que la capacidad diaria de pedidos,
         * para que nunca coincida con el de un pedido registrado.
         */
        const val ID_INICIAL_COMBINADOS: Int = 1001

        private var siguienteIdCombinado: Int = ID_INICIAL_COMBINADOS
    }
}
