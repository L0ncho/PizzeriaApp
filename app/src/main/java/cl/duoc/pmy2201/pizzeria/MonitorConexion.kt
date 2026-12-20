package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.app.Application
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/**
 * Callback del ciclo de vida de las Activities, registrado por [PizzeriaApplication], que sigue los cambios de red
 * y los avisa con un Toast. Cada Activity registra su [ReceptorConexion] al hacerse visible y lo quita al dejar de
 * verse, así la app escucha la red solo cuando hay una pantalla donde avisar; se guardan por Activity porque en un
 * cambio de sección puede haber dos visibles.
 *
 * Escucha tres acciones porque ninguna basta sola: `CONNECTIVITY_ACTION` (ya no llega en Android 17),
 * `WIFI_STATE_CHANGED_ACTION` (encender o apagar el Wi-Fi) y `NETWORK_STATE_CHANGED_ACTION` (conectarse a una red,
 * que llega después de encenderlo). El receptor es no exportado: otras apps no le envían broadcasts, pero los del
 * sistema sí llegan.
 *
 * Solo avisa cuando el tipo cambia, así un mismo cambio que llega por varias acciones o receptores no se repite.
 * Con Wi-Fi informa la cantidad de pedidos del día; con datos móviles o sin conexión, el aviso correspondiente.
 *
 * @param pedidoRepository Pedidos del día, para informar su cantidad al volver el Wi-Fi.
 */
class MonitorConexion(private val pedidoRepository: PedidoRepository) : Application.ActivityLifecycleCallbacks {

    /** Receptor registrado por cada Activity visible. */
    private val receptores: MutableMap<Activity, ReceptorConexion> = mutableMapOf()

    private val _conexion: MutableStateFlow<TipoConexion?> = MutableStateFlow(null)

    /** Último tipo de conexión publicado; `null` hasta el primer cambio de red con una Activity visible. */
    val conexion: StateFlow<TipoConexion?> = _conexion.asStateFlow()

    override fun onActivityStarted(activity: Activity) {
        val receptor: ReceptorConexion = ReceptorConexion { tipo: TipoConexion -> publicar(tipo, activity) }
        val filtro: IntentFilter = IntentFilter().apply {
            @Suppress("DEPRECATION")
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(activity, receptor, filtro, ContextCompat.RECEIVER_NOT_EXPORTED)
        receptores[activity] = receptor
    }

    override fun onActivityStopped(activity: Activity) {
        receptores.remove(activity)?.let { receptor: ReceptorConexion -> activity.unregisterReceiver(receptor) }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit

    /** Publica [tipo] y lo avisa con un Toast en [activity], salvo que sea igual al último publicado. */
    private fun publicar(tipo: TipoConexion, activity: Activity) {
        if (tipo == _conexion.value) return
        _conexion.value = tipo
        val texto: String = when (tipo) {
            TipoConexion.WIFI -> {
                val cantidad: Int = pedidoRepository.pedidos.value.size
                activity.resources.getQuantityString(UiR.plurals.conexion_wifi, cantidad, cantidad)
            }
            TipoConexion.DATOS_MOVILES -> activity.getString(UiR.string.conexion_datos_moviles)
            TipoConexion.SIN_CONEXION -> activity.getString(UiR.string.conexion_sin_internet)
        }
        Toast.makeText(activity, texto, Toast.LENGTH_SHORT).show()
    }
}
