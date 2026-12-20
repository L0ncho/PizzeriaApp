package cl.duoc.pmy2201.pizzeria.model

/**
 * Repartidor que entrega los pedidos. No se modifica después de creado: un cambio de disponibilidad crea
 * una copia con [copiar], para que el repositorio publique una lista distinta y su `StateFlow` emita.
 *
 * @property id Identificador del repartidor.
 * @param nombre Nombre del repartidor.
 * @param telefono Teléfono de contacto.
 * @property disponible Indica si puede recibir un pedido.
 * @property distanciaKm Distancia simulada a la pizzería, en kilómetros; se asigna primero al más cercano.
 */
class Repartidor(
    val id: Int,
    nombre: String,
    telefono: String,
    val disponible: Boolean,
    val distanciaKm: Double
) : Usuario(nombre, telefono) {

    /** Retorna la descripción de [Usuario.describir] seguida de `" - Distancia: X km"`. */
    override fun describir(): String = "${super.describir()} - Distancia: $distanciaKm km"

    /** Retorna una copia con [disponible]. */
    fun copiar(disponible: Boolean): Repartidor = Repartidor(
        id = id,
        nombre = nombre,
        telefono = telefono,
        disponible = disponible,
        distanciaKm = distanciaKm
    )

    /**
     * Retorna una copia de [pedido] en [EstadoPedido.ENTREGADO] si está [EstadoPedido.EN_CAMINO] y lo lleva este
     * repartidor, o null si no. No agrega el cambio al historial ni libera al repartidor: eso lo hace `PedidoService`.
     */
    fun entregarPedido(pedido: Pedido): Pedido? =
        if (pedido.estado == EstadoPedido.EN_CAMINO && pedido.repartidor?.id == id) {
            pedido.copiar(estado = EstadoPedido.ENTREGADO)
        } else {
            null
        }
}
