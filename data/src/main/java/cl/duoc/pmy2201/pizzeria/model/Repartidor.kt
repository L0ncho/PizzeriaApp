package cl.duoc.pmy2201.pizzeria.model

/**
 * Repartidor encargado de entregar pedidos.
 *
 * @property id Identificador del repartidor.
 * @param nombre Nombre del repartidor.
 * @param telefono Teléfono de contacto.
 * @property disponible Indica si puede recibir un pedido.
 * @property distanciaKm Distancia simulada a la pizzería, en kilómetros.
 *
 * El repartidor no se modifica después de creado: un cambio de disponibilidad crea una copia con [copiar].
 */
class Repartidor(
    val id: Int,
    nombre: String,
    telefono: String,
    val disponible: Boolean,
    val distanciaKm: Double
) : Usuario(nombre, telefono) {

    /**
     * Retorna la descripción de [Usuario.describir] y agrega la [distanciaKm], por ejemplo
     * `"Matías Rojas - Teléfono: +56 (9) 1111-1111 - Distancia: 3.5 km"`.
     */
    override fun describir(): String = "${super.describir()} - Distancia: $distanciaKm km"

    /** Retorna un repartidor nuevo con los mismos datos y la [disponible] indicada. No modifica este repartidor. */
    fun copiar(disponible: Boolean): Repartidor = Repartidor(
        id = id,
        nombre = nombre,
        telefono = telefono,
        disponible = disponible,
        distanciaKm = distanciaKm
    )

    /**
     * Si [pedido] está [EstadoPedido.EN_CAMINO] y lo lleva este repartidor, retorna una copia del pedido
     * en [EstadoPedido.ENTREGADO]; si no, retorna null. No modifica el pedido ni la disponibilidad
     * del repartidor: eso lo hace el servicio a través de los repositorios.
     */
    fun entregarPedido(pedido: Pedido): Pedido? =
        if (pedido.estado == EstadoPedido.EN_CAMINO && pedido.repartidor?.id == id) {
            pedido.copiar(estado = EstadoPedido.ENTREGADO)
        } else {
            null
        }
}
