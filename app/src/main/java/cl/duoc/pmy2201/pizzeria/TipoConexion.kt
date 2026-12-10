package cl.duoc.pmy2201.pizzeria

/** Tipo de conexión a internet que usa el dispositivo. */
enum class TipoConexion {
    WIFI,
    DATOS_MOVILES,
    SIN_CONEXION
}

/**
 * Clasifica la conexión según los transportes de la red activa. El Wi-Fi tiene prioridad: si la red
 * informa ambos transportes, se considera [TipoConexion.WIFI].
 *
 * Es una función pura, sin dependencias de Android, para poder probarla sin emulador.
 *
 * @param tieneWifi Si la red activa usa Wi-Fi.
 * @param tieneDatosMoviles Si la red activa usa datos móviles.
 */
fun clasificarConexion(tieneWifi: Boolean, tieneDatosMoviles: Boolean): TipoConexion = when {
    tieneWifi -> TipoConexion.WIFI
    tieneDatosMoviles -> TipoConexion.DATOS_MOVILES
    else -> TipoConexion.SIN_CONEXION
}
