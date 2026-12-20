package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta

/**
 * Campos de los formularios de cuenta (crear cuenta, configuración inicial y recuperación), usados para saber
 * cuáles están tocados y bajo cuál va cada error. [CONTRASENA] es también la nueva contraseña al restablecer.
 */
enum class CampoCuenta {
    NOMBRE,
    TELEFONO,
    CORREO,
    DIRECCION,
    CONTRASENA,
    CONFIRMACION,
    CODIGO
}

/** Retorna el campo bajo el que se muestra [error]. */
fun campoDe(error: ErrorCuenta): CampoCuenta = when (error) {
    ErrorCuenta.NOMBRE_INVALIDO -> CampoCuenta.NOMBRE
    ErrorCuenta.TELEFONO_INVALIDO -> CampoCuenta.TELEFONO
    ErrorCuenta.CORREO_INVALIDO, ErrorCuenta.CORREO_CORPORATIVO, ErrorCuenta.CORREO_EN_USO -> CampoCuenta.CORREO
    ErrorCuenta.DIRECCION_INVALIDA -> CampoCuenta.DIRECCION
    ErrorCuenta.CONTRASENA_DEBIL -> CampoCuenta.CONTRASENA
    ErrorCuenta.CONTRASENAS_DISTINTAS -> CampoCuenta.CONFIRMACION
    ErrorCuenta.CODIGO_INVALIDO -> CampoCuenta.CODIGO
}

/** Retorna [errores] sin los que pertenecen a [campo]. */
internal fun quitarErroresDe(errores: Set<ErrorCuenta>, campo: CampoCuenta): Set<ErrorCuenta> =
    errores.filterTo(mutableSetOf()) { error: ErrorCuenta -> campoDe(error) != campo }

/**
 * Errores visibles de un formulario de cuenta: los de [validacion] cuyo campo está en [tocados], más los del
 * último envío ([erroresEnvio]) que aún no se corrigen editando su campo.
 */
internal fun erroresVisibles(
    validacion: Set<ErrorCuenta>,
    tocados: Set<CampoCuenta>,
    erroresEnvio: Set<ErrorCuenta>
): Set<ErrorCuenta> =
    validacion.filterTo(mutableSetOf()) { error: ErrorCuenta -> campoDe(error) in tocados } + erroresEnvio
