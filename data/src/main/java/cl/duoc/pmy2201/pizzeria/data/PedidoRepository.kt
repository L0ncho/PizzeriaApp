package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Pedido
import kotlinx.coroutines.flow.StateFlow

/**
 * Guarda los pedidos registrados en el día. Es la única fuente de verdad de los pedidos:
 * los expone como [StateFlow] de solo lectura para que todos los que los consultan vean el mismo estado.
 */
interface PedidoRepository {

    /** Pedidos del día, en orden de registro. */
    val pedidos: StateFlow<List<Pedido>>

    /** Agrega [pedido] al final de [pedidos]. */
    fun agregar(pedido: Pedido)
}
