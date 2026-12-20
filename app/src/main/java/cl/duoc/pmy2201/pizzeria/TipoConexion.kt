package cl.duoc.pmy2201.pizzeria

/** Tipo de conexión a internet que usa el dispositivo. */
enum class TipoConexion {
    /** Conectado a una red Wi-Fi, aunque también haya datos móviles. */
    WIFI,

    /** Sin Wi-Fi, con datos móviles. */
    DATOS_MOVILES,

    /** Sin Wi-Fi ni datos móviles. */
    SIN_CONEXION
}

/**
 * Clasifica la conexión; el Wi-Fi tiene prioridad si hay ambos. Es una función pura, sin Android, para probarla
 * sin emulador.
 *
 * @param tieneWifi Si hay Wi-Fi conectado.
 * @param tieneDatosMoviles Si alguna red disponible usa datos móviles.
 */
fun clasificarConexion(tieneWifi: Boolean, tieneDatosMoviles: Boolean): TipoConexion = when {
    tieneWifi -> TipoConexion.WIFI
    tieneDatosMoviles -> TipoConexion.DATOS_MOVILES
    else -> TipoConexion.SIN_CONEXION
}
