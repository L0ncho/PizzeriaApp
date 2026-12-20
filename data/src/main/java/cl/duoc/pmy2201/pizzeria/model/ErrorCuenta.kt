package cl.duoc.pmy2201.pizzeria.model

/** Errores de validación al crear una cuenta o restablecer su contraseña, cada uno asociado a un campo. */
enum class ErrorCuenta {
    NOMBRE_INVALIDO,
    TELEFONO_INVALIDO,
    CORREO_INVALIDO,

    /** El correo es del dominio de la pizzería, que no se acepta para un cliente. */
    CORREO_CORPORATIVO,
    CORREO_EN_USO,
    DIRECCION_INVALIDA,

    /** La contraseña no cumple el mínimo de largo, letras y números (ver `esContrasenaValida`). */
    CONTRASENA_DEBIL,
    CONTRASENAS_DISTINTAS,

    /** Código de recuperación incorrecto, vencido, agotado o inexistente; todos los casos se informan igual. */
    CODIGO_INVALIDO
}
