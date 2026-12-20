package cl.duoc.pmy2201.pizzeria.model

/**
 * Entrada del historial de un pedido: el estado al que pasó y cuándo.
 *
 * @property estado Estado al que pasó el pedido.
 * @property momento Momento del cambio, en milisegundos desde epoch.
 */
data class CambioEstado(
    val estado: EstadoPedido,
    val momento: Long
)
