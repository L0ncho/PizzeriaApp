package cl.duoc.pmy2201.pizzeria.model

/**
 * Cuenta de acceso a la app. Es inmutable: cada cambio crea una copia que reemplaza a la anterior en el repositorio.
 * La contraseña y el código de recuperación nunca se guardan en texto plano, solo su hash con [sal].
 *
 * @property correo Correo de acceso, normalizado con [normalizarCorreo].
 * @property rol Rol con el que entra la cuenta.
 * @property sal Sal aleatoria de la cuenta, en hexadecimal; cambia al restablecer la contraseña.
 * @property hash Hash de la contraseña, en hexadecimal.
 * @property intentosFallidos Contraseñas incorrectas seguidas desde el último ingreso correcto, bloqueo o restablecimiento.
 * @property bloqueadaHasta Momento, en milisegundos, hasta el que la cuenta está bloqueada, o null si no lo está.
 * @property hashCodigo Hash del código de recuperación vigente, o null si no hay código.
 * @property codigoVenceEn Momento, en milisegundos, en que vence el código de recuperación, o null si no hay código.
 * @property intentosCodigo Códigos incorrectos ingresados para el código de recuperación actual.
 */
data class Cuenta(
    val correo: String,
    val rol: Rol,
    val sal: String,
    val hash: String,
    val intentosFallidos: Int = 0,
    val bloqueadaHasta: Long? = null,
    val hashCodigo: String? = null,
    val codigoVenceEn: Long? = null,
    val intentosCodigo: Int = 0
) {

    companion object {

        /** Retorna [correo] sin espacios en los extremos y en minúsculas, la forma en que se guarda y se busca. */
        fun normalizarCorreo(correo: String): String = correo.trim().lowercase()
    }
}
