package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.Pedido

/** Resultado de [PedidoService.registrarPedido]. */
sealed class ResultadoRegistro {

    /**
     * El pedido fue registrado y sus ingredientes descontados.
     *
     * @property pedido Pedido creado.
     */
    data class Registrado(val pedido: Pedido) : ResultadoRegistro()

    /**
     * Faltan ingredientes; no se modificó nada.
     *
     * @property resultado Ingredientes faltantes.
     */
    data class Rechazado(val resultado: ResultadoVerificacion.Insuficiente) : ResultadoRegistro()

    /** Ya se alcanzó la capacidad de pedidos del día; no se modificó nada. */
    object SinCapacidad : ResultadoRegistro()
}
