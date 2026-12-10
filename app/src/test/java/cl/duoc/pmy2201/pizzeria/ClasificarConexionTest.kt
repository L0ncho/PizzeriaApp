package cl.duoc.pmy2201.pizzeria

import kotlin.test.Test
import kotlin.test.assertEquals

/** Pruebas de [clasificarConexion]: el Wi-Fi tiene prioridad sobre los datos móviles. */
class ClasificarConexionTest {

    @Test
    fun soloWifiEsWifi() {
        val tipo: TipoConexion = clasificarConexion(tieneWifi = true, tieneDatosMoviles = false)
        assertEquals(TipoConexion.WIFI, tipo)
    }

    @Test
    fun wifiYDatosMovilesPriorizaWifi() {
        val tipo: TipoConexion = clasificarConexion(tieneWifi = true, tieneDatosMoviles = true)
        assertEquals(TipoConexion.WIFI, tipo)
    }

    @Test
    fun soloDatosMovilesEsDatosMoviles() {
        val tipo: TipoConexion = clasificarConexion(tieneWifi = false, tieneDatosMoviles = true)
        assertEquals(TipoConexion.DATOS_MOVILES, tipo)
    }

    @Test
    fun sinWifiNiDatosEsSinConexion() {
        val tipo: TipoConexion = clasificarConexion(tieneWifi = false, tieneDatosMoviles = false)
        assertEquals(TipoConexion.SIN_CONEXION, tipo)
    }
}
