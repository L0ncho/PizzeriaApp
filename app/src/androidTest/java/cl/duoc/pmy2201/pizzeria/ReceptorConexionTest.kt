package cl.duoc.pmy2201.pizzeria

import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Tiempo máximo, en milisegundos, que se espera a que el monitor publique un cambio de red. */
private const val ESPERA_CONEXION_MILLIS: Long = 15_000L

/**
 * Prueba de [ReceptorConexion] y [MonitorConexion] con la [PizzeriaApplication] real: apaga y prende el Wi-Fi
 * del dispositivo y comprueba que [MonitorConexion.conexion] cambia.
 *
 * Mientras tanto queda abierta [MainActivity], porque el monitor solo registra el receptor con una Activity
 * visible. Al terminar, el Wi-Fi queda siempre encendido, aunque la prueba falle.
 */
class ReceptorConexionTest {

    private val monitor: MonitorConexion =
        ApplicationProvider.getApplicationContext<PizzeriaApplication>().monitorConexion

    @Before
    fun prepararPermisos() {
        concederNotificaciones()
        iniciarSesionPersonal()
    }

    @After
    fun encenderWifi() {
        cerrarSesionDePrueba()
        cambiarWifi(encendido = true)
    }

    /**
     * Enciende o apaga el Wi-Fi con un comando de shell y espera a que termine, leyendo su salida.
     * Desde Android 11 (API 30) se usa `cmd wifi set-wifi-enabled`, la vía soportada en versiones nuevas;
     * en versiones anteriores, `svc wifi`.
     */
    private fun cambiarWifi(encendido: Boolean) {
        val comando: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (encendido) "cmd wifi set-wifi-enabled enabled" else "cmd wifi set-wifi-enabled disabled"
        } else {
            if (encendido) "svc wifi enable" else "svc wifi disable"
        }
        val salida: ParcelFileDescriptor =
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(comando)
        ParcelFileDescriptor.AutoCloseInputStream(salida).use { flujo: ParcelFileDescriptor.AutoCloseInputStream ->
            flujo.readBytes()
        }
    }

    @Test
    fun apagarYPrenderWifiActualizaLaConexion() {
        ActivityScenario.launch(MainActivity::class.java).use {
            cambiarWifi(encendido = false)
            val sinWifi: Boolean = esperarHasta(ESPERA_CONEXION_MILLIS) {
                val actual: TipoConexion? = monitor.conexion.value
                actual != null && actual != TipoConexion.WIFI
            }
            assertTrue(sinWifi)

            cambiarWifi(encendido = true)
            val conWifi: Boolean = esperarHasta(ESPERA_CONEXION_MILLIS) {
                monitor.conexion.value == TipoConexion.WIFI
            }
            assertTrue(conWifi)
        }
    }
}
