package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import cl.duoc.pmy2201.pizzeria.model.Repartidor

/**
 * Repartidor tal como se muestra en la sección Repartidores: sus datos y el pedido que lleva.
 * Se arma en el ViewModel porque el repartidor no guarda qué pedido lleva; eso sale de los pedidos.
 *
 * @property repartidor Repartidor con su disponibilidad vigente.
 * @property idPedidoEnReparto Id del pedido En camino que lleva, o null si no lleva ninguno.
 */
data class RepartidorEnVista(
    val repartidor: Repartidor,
    val idPedidoEnReparto: Int?
)
