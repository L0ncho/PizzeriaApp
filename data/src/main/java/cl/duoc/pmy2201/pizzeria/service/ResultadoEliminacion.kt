package cl.duoc.pmy2201.pizzeria.service

/**
 * Resultado de intentar eliminar un cliente.
 */
sealed class ResultadoEliminacion {

    /** El cliente tiene pedidos Recepcionados, En preparación o En camino; no se eliminó. */
    object ConPedidosEnCurso : ResultadoEliminacion()

    /** El cliente fue eliminado; sus pedidos terminados se conservan. */
    object Eliminado : ResultadoEliminacion()
}
