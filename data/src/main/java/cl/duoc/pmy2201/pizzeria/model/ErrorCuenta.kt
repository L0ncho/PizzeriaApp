package cl.duoc.pmy2201.pizzeria.model

/**
 * Errores al crear una cuenta; cada uno se muestra como aviso bajo su campo del formulario.
 */
enum class ErrorCuenta {
    NOMBRE_INVALIDO,
    TELEFONO_INVALIDO,
    CORREO_INVALIDO,
    CORREO_CORPORATIVO,
    CORREO_EN_USO,
    DIRECCION_INVALIDA,
    CONTRASENA_DEBIL,
    CONTRASENAS_DISTINTAS
}
