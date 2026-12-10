package cl.duoc.pmy2201.pizzeria.model

/**
 * Estados por los que pasa un pedido.
 *
 * @property descripcion Texto legible del estado.
 * @property completado Indica si el pedido ya fue completado; solo es `true` en [ENTREGADO].
 */
enum class EstadoPedido(val descripcion: String, val completado: Boolean) {
    RECEPCIONADO("Recepcionado", false),
    EN_PREPARACION("En preparación", false),
    EN_CAMINO("En camino", false),
    ENTREGADO("Entregado", true),
    CANCELADO_EN_RECEPCION("Cancelado en recepción", false),
    CANCELADO_EN_PREPARACION("Cancelado en preparación", false)
}
