package cl.duoc.pmy2201.pizzeria.model

/**
 * Estados de un pedido. Avanza de a uno: [RECEPCIONADO] → [EN_PREPARACION] → [EN_CAMINO] → [ENTREGADO].
 * Los dos estados cancelados son finales (ver [Pedido.estadoCancelacion]).
 *
 * @property descripcion Nombre del estado para mostrar.
 * @property completado Solo es `true` en [ENTREGADO].
 */
enum class EstadoPedido(val descripcion: String, val completado: Boolean) {
    RECEPCIONADO("Recepcionado", false),
    EN_PREPARACION("En preparación", false),
    EN_CAMINO("En camino", false),
    ENTREGADO("Entregado", true),
    CANCELADO_EN_RECEPCION("Cancelado en recepción", false),
    CANCELADO_EN_PREPARACION("Cancelado en preparación", false);

    /** Indica si el pedido todavía no termina, es decir, si no está entregado ni cancelado. */
    val enCurso: Boolean
        get() = when (this) {
            RECEPCIONADO, EN_PREPARACION, EN_CAMINO -> true
            ENTREGADO, CANCELADO_EN_RECEPCION, CANCELADO_EN_PREPARACION -> false
        }
}
