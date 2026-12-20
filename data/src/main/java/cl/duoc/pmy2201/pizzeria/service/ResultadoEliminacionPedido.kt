package cl.duoc.pmy2201.pizzeria.service

/** Resultado de [PedidoService.eliminar]. */
sealed class ResultadoEliminacionPedido {

    /** No existe un pedido con ese id. */
    object NoEncontrado : ResultadoEliminacionPedido()

    /** El pedido todavía está en curso (no entregado ni cancelado); no se eliminó. */
    object EnCurso : ResultadoEliminacionPedido()

    /** El pedido, entregado o cancelado, fue eliminado. */
    object Eliminado : ResultadoEliminacionPedido()
}
