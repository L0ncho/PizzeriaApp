package cl.duoc.pmy2201.pizzeria.service

/**
 * Filtro de la lista de pedidos según su estado (ver [PedidoService.listar]).
 */
enum class FiltroPedidos {
    TODOS,
    EN_CURSO,
    ENTREGADOS,
    CANCELADOS
}
