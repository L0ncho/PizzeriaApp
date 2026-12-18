package cl.duoc.pmy2201.pizzeria.model

/**
 * Errores al crear una cuenta o restablecer su contraseña; cada uno se muestra como aviso bajo su campo del formulario.
 */
enum class ErrorCuenta {
    NOMBRE_INVALIDO,
    TELEFONO_INVALIDO,
    CORREO_INVALIDO,
    CORREO_CORPORATIVO,
    CORREO_EN_USO,
    DIRECCION_INVALIDA,
    CONTRASENA_DEBIL,
    CONTRASENAS_DISTINTAS,

    /** Código de recuperación incorrecto, vencido, agotado o inexistente; se muestra el mismo aviso en todos los casos. */
    CODIGO_INVALIDO
}
