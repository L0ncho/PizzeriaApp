package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta

/** Resultado de crear una cuenta o restablecer su contraseña en [AutenticacionService]. */
sealed class ResultadoCuenta {

    /** La cuenta fue creada o su contraseña restablecida. */
    object Exitoso : ResultadoCuenta()

    /**
     * Uno o más datos no son válidos; no se creó la cuenta ni se cambió la contraseña.
     *
     * @property errores Todos los errores encontrados.
     */
    data class Invalido(val errores: Set<ErrorCuenta>) : ResultadoCuenta()

    /** El administrador ya estaba configurado; no se creó nada. */
    object YaConfigurado : ResultadoCuenta()
}
