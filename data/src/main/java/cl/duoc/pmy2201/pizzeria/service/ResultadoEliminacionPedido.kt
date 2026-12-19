package cl.duoc.pmy2201.pizzeria.service

/**
 * Resultado de intentar eliminar un pedido.
 */
sealed class ResultadoEliminacionPedido {

    /** No existe un pedido con ese id. */
    object NoEncontrado : ResultadoEliminacionPedido()

    /** El pedido está Recepcionado, En preparación o En camino; no se eliminó. */
    object EnCurso : ResultadoEliminacionPedido()

    /** El pedido, entregado o cancelado, fue eliminado. */
    object Eliminado : ResultadoEliminacionPedido()
}
