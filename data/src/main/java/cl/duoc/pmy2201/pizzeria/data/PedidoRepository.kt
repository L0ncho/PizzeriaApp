package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Pedido
import kotlinx.coroutines.flow.StateFlow

/** Pedidos registrados en el día, expuestos como [StateFlow] de solo lectura. */
interface PedidoRepository {

    /** Pedidos del día, en orden de registro. */
    val pedidos: StateFlow<List<Pedido>>

    /** Cantidad de pedidos agregados en el día, incluidos los que después se eliminaron. */
    val totalRegistrados: Int

    /** Agrega [pedido] al final. */
    fun agregar(pedido: Pedido)

    /**
     * Reemplaza, en la misma posición, el pedido con el mismo `idPedido` que [pedido]: la copia de un pedido
     * que cambió de estado o de cliente.
     */
    fun reemplazar(pedido: Pedido)

    /** Quita el pedido con [idPedido], sin reducir [totalRegistrados]. */
    fun eliminar(idPedido: Int)
}
