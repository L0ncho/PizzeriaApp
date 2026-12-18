package cl.duoc.pmy2201.pizzeria.model

/**
 * Cuenta de acceso a la app. Es inmutable: cada cambio crea una copia que reemplaza a la anterior en el repositorio.
 *
 * @property correo Correo de acceso, normalizado con [normalizarCorreo].
 * @property rol Rol con el que entra la cuenta.
 * @property sal Sal aleatoria usada para calcular [hash], en hexadecimal.
 * @property hash Hash de la contraseña con [sal], en hexadecimal; la contraseña nunca se guarda en texto plano.
 * @property intentosFallidos Contraseñas incorrectas seguidas desde el último ingreso correcto o el último bloqueo.
 * @property bloqueadaHasta Momento, en milisegundos, hasta el que la cuenta está bloqueada, o null si no lo está.
 */
data class Cuenta(
    val correo: String,
    val rol: Rol,
    val sal: String,
    val hash: String,
    val intentosFallidos: Int = 0,
    val bloqueadaHasta: Long? = null
) {

    companion object {

        /** Retorna [correo] sin espacios en los extremos y en minúsculas, la forma en que se guarda y se busca. */
        fun normalizarCorreo(correo: String): String = correo.trim().lowercase()
    }
}
