package cl.duoc.pmy2201.pizzeria

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import android.net.wifi.WifiManager
import androidx.core.content.IntentCompat

/**
 * Receptor de los cambios de red. [MonitorConexion] lo registra con tres acciones:
 * `ConnectivityManager.CONNECTIVITY_ACTION`, `WifiManager.WIFI_STATE_CHANGED_ACTION` y
 * `WifiManager.NETWORK_STATE_CHANGED_ACTION` (el porqué de cada una está en [MonitorConexion]). Con cada una
 * decide si hay Wi-Fi y si hay datos móviles, lo clasifica con [clasificarConexion] y avisa el resultado a
 * [alCambiar].
 *
 * **Si hay Wi-Fi** se decide según la acción:
 * - `CONNECTIVITY_ACTION`: con las capacidades ([NetworkCapabilities]) de la red activa, porque esta acción
 *   se envía después de que la red activa cambió.
 * - `WIFI_STATE_CHANGED_ACTION`: nunca hay Wi-Fi conectado. Si el Wi-Fi se apaga (`WIFI_STATE_DISABLING` o
 *   `WIFI_STATE_DISABLED`) no hay Wi-Fi; si se enciende (`WIFI_STATE_ENABLED`), todavía no se conecta a ninguna red:
 *   eso lo avisa después `NETWORK_STATE_CHANGED_ACTION`.
 * - `NETWORK_STATE_CHANGED_ACTION`: con el [NetworkInfo] del extra `WifiManager.EXTRA_NETWORK_INFO`; hay Wi-Fi
 *   si está conectado.
 *
 * Las acciones de Wi-Fi se resuelven con los datos del propio intent, y no con la red activa, por una carrera
 * de tiempos: al encender el Wi-Fi, `NETWORK_STATE_CHANGED_ACTION` llega antes de que `ConnectivityManager`
 * cambie la red activa, que en ese momento sigue siendo la de datos móviles. En Android 17 tampoco llega después
 * `CONNECTIVITY_ACTION` que lo corrija, así que leer la red activa dejaría la conexión pegada en datos móviles.
 *
 * **Si hay datos móviles** se decide igual en todos los casos: si alguna red disponible tiene transporte celular.
 * Así el paso de Wi-Fi a datos móviles tampoco depende de que la red activa ya haya cambiado.
 *
 * [NetworkInfo] está deprecado desde API 29 y `ConnectivityManager.allNetworks` desde API 31 (se recomienda
 * `NetworkCallback`), pero ambos siguen funcionando y son la forma de leer estos datos desde un broadcast;
 * por eso se usan con `@Suppress("DEPRECATION")`.
 *
 * Se registra en tiempo de ejecución y no en el manifest porque, desde Android 7, `CONNECTIVITY_ACTION` ya no se
 * entrega a los receptores declarados en el manifest: solo llega a los registrados con `registerReceiver`
 * mientras están activos.
 *
 * `CONNECTIVITY_ACTION` está deprecada desde API 28. Siguió llegando a los receptores registrados en tiempo de
 * ejecución, pero en Android 17 ya no se entrega; por eso se escuchan también las acciones de Wi-Fi.
 * La alternativa a futuro es `ConnectivityManager.NetworkCallback`.
 *
 * Se ignora el broadcast inicial ([isInitialStickyBroadcast]): las tres acciones son sticky y Android las
 * entrega apenas se registra el receptor con el estado actual. Eso no es un cambio, y como se registra
 * un receptor cada vez que una Activity se hace visible, avisarlo repetiría el mismo aviso en cada pantalla.
 *
 * @param alCambiar Función que recibe el tipo de conexión después de cada cambio de red.
 */
class ReceptorConexion(private val alCambiar: (TipoConexion) -> Unit) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (isInitialStickyBroadcast) return
        val conectividad: ConnectivityManager = context.getSystemService(ConnectivityManager::class.java)
        val tieneWifi: Boolean = when (intent.action) {
            WifiManager.WIFI_STATE_CHANGED_ACTION -> false
            WifiManager.NETWORK_STATE_CHANGED_ACTION -> wifiConectado(intent)
            else -> redActivaEsWifi(conectividad)
        }
        val tipo: TipoConexion = clasificarConexion(
            tieneWifi = tieneWifi,
            tieneDatosMoviles = hayDatosMoviles(conectividad)
        )
        alCambiar(tipo)
    }

    /** Indica si el [NetworkInfo] de un `NETWORK_STATE_CHANGED_ACTION` informa el Wi-Fi conectado. */
    @Suppress("DEPRECATION")
    private fun wifiConectado(intent: Intent): Boolean {
        val informacion: NetworkInfo? =
            IntentCompat.getParcelableExtra(intent, WifiManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
        return informacion?.isConnected == true
    }

    /** Indica si la red activa usa Wi-Fi; se usa con `CONNECTIVITY_ACTION`. */
    private fun redActivaEsWifi(conectividad: ConnectivityManager): Boolean {
        val redActiva: Network? = conectividad.activeNetwork
        val capacidades: NetworkCapabilities? = conectividad.getNetworkCapabilities(redActiva)
        return capacidades?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }

    /** Indica si alguna red disponible, sea o no la activa, usa datos móviles. */
    @Suppress("DEPRECATION")
    private fun hayDatosMoviles(conectividad: ConnectivityManager): Boolean =
        conectividad.allNetworks.any { red: Network ->
            conectividad.getNetworkCapabilities(red)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        }
}
