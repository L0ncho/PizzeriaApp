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

    /** Cantidad de pedidos agregados en el día, incluidos los que después se eliminaron. */
    val totalRegistrados: Int

    /** Agrega [pedido] al final de [pedidos]. */
    fun agregar(pedido: Pedido)

    /**
     * Reemplaza el pedido que tiene el mismo idPedido que [pedido], en la misma posición, y publica la lista.
     * Se usa para guardar la copia de un pedido que cambió de estado o de repartidor.
     */
    fun reemplazar(pedido: Pedido)

    /** Quita de [pedidos] el pedido con id [idPedido] y publica la lista. No reduce [totalRegistrados]. */
    fun eliminar(idPedido: Int)
}
