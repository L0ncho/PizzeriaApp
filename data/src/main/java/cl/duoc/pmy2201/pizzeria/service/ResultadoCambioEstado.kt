package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.Pedido

/**
 * Resultado de intentar avanzar o cancelar un pedido.
 */
sealed class ResultadoCambioEstado {

    /**
     * El cambio se aplicó y el pedido nuevo quedó guardado en el repositorio.
     *
     * @property pedido Pedido con su nuevo estado.
     */
    data class Actualizado(val pedido: Pedido) : ResultadoCambioEstado()

    /** No existe un pedido con el id indicado; no se modificó nada. */
    object NoEncontrado : ResultadoCambioEstado()

    /** El estado actual del pedido no admite el cambio pedido; no se modificó nada. */
    object NoPermitido : ResultadoCambioEstado()

    /** No hay un repartidor disponible para que el pedido salga a reparto; no se modificó nada. */
    object SinRepartidor : ResultadoCambioEstado()
}
