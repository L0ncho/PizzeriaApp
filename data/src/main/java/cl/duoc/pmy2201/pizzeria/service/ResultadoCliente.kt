package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.Cliente

/** Resultado de crear o editar un cliente en [GestionClientesService]. */
sealed class ResultadoCliente {

    /**
     * Uno o más campos no son válidos; no se guardó nada.
     *
     * @property campos Todos los campos inválidos.
     */
    data class Invalido(val campos: Set<CampoCliente>) : ResultadoCliente()

    /** Ya existe otro cliente igual (ver [Cliente.equals]); no se guardó nada. */
    object Duplicado : ResultadoCliente()

    /**
     * El cliente fue guardado.
     *
     * @property cliente Cliente guardado.
     */
    data class Guardado(val cliente: Cliente) : ResultadoCliente()
}
