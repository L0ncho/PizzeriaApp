package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta

/**
 * Resultado de intentar crear una cuenta.
 */
sealed class ResultadoCuenta {

    /** La cuenta fue creada. */
    object Exitoso : ResultadoCuenta()

    /**
     * Uno o más datos no son válidos; no se creó nada.
     *
     * @property errores Todos los errores encontrados.
     */
    data class Invalido(val errores: Set<ErrorCuenta>) : ResultadoCuenta()

    /** El administrador ya estaba configurado; no se creó nada. */
    object YaConfigurado : ResultadoCuenta()
}
