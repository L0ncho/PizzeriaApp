package cl.duoc.pmy2201.pizzeria.service

/** Resultado de [GestionClientesService.eliminar]. */
sealed class ResultadoEliminacion {

    /** El cliente tiene pedidos en curso (no entregados ni cancelados); no se eliminó. */
    object ConPedidosEnCurso : ResultadoEliminacion()

    /** El cliente fue eliminado; sus pedidos terminados se conservan. */
    object Eliminado : ResultadoEliminacion()
}
