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
 * Broadcast Receiver de los cambios de red, registrado en tiempo de ejecución por [MonitorConexion]: desde
 * Android 7, `CONNECTIVITY_ACTION` no llega a los receptores del manifest. Con cada acción decide si hay Wi-Fi
 * y si hay datos móviles, lo clasifica con [clasificarConexion] y lo avisa a [alCambiar].
 *
 * Wi-Fi, según la acción:
 * - `CONNECTIVITY_ACTION`: si la red activa usa Wi-Fi.
 * - `WIFI_STATE_CHANGED_ACTION`: nunca; al encenderse aún no se conecta, y eso lo avisa la acción siguiente.
 * - `NETWORK_STATE_CHANGED_ACTION`: si el `NetworkInfo` del intent está conectado.
 *
 * Las acciones de Wi-Fi se leen del intent y no de la red activa por una carrera de tiempos: al encender el Wi-Fi,
 * la acción llega cuando la red activa todavía es la de datos móviles, y en Android 17 no llega después
 * `CONNECTIVITY_ACTION` que lo corrija. Datos móviles, siempre: si alguna red disponible tiene transporte celular.
 *
 * Ignora el broadcast inicial de las acciones sticky: no es un cambio, y repetiría el aviso en cada Activity que
 * se hace visible. Usa APIs deprecadas (`NetworkInfo`, `allNetworks`) porque son la forma de leer estos datos
 * desde un broadcast.
 *
 * @param alCambiar Recibe el tipo de conexión después de cada cambio de red.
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
