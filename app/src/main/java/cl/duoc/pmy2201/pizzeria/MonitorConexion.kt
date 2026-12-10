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
 * Sigue los cambios de red mientras la app tiene alguna Activity visible y avisa al operador con un Toast.
 * Lo crea y registra [PizzeriaApplication] como callback del ciclo de vida de las Activities.
 *
 * Cada Activity que se hace visible (`onActivityStarted`) registra su propio [ReceptorConexion] y lo desregistra
 * al dejar de verse (`onActivityStopped`). El receptor escucha tres acciones, porque ninguna basta sola:
 * - `ConnectivityManager.CONNECTIVITY_ACTION`: cualquier cambio de la red activa, en las versiones que aún la
 *   entregan a receptores dinámicos; en Android 17 ya no llega.
 * - `WifiManager.WIFI_STATE_CHANGED_ACTION`: el Wi-Fi se enciende o se apaga.
 * - `WifiManager.NETWORK_STATE_CHANGED_ACTION`: el Wi-Fi se conecta o se desconecta de una red. Hace falta
 *   porque, al encenderlo, la conexión llega después del encendido.
 *
 * Un mismo cambio puede llegar por varias acciones; como solo se avisa cuando el tipo cambia, no se duplican
 * avisos. En Android 17, donde no llega `CONNECTIVITY_ACTION`, cambiar solo los datos móviles (con el Wi-Fi
 * apagado) no genera aviso, porque ninguna de las acciones de Wi-Fi se emite.
 *
 * Así la app escucha la red solo mientras hay una pantalla donde mostrar el aviso, y ningún receptor queda
 * registrado en una Activity detenida o destruida. Los receptores se guardan por Activity porque durante un
 * cambio de sección pueden estar dos visibles a la vez.
 *
 * El receptor se registra como no exportado ([ContextCompat.RECEIVER_NOT_EXPORTED]): otras apps no pueden
 * enviarle broadcasts, pero los del sistema, como el cambio de red, sí le llegan.
 *
 * Cuando llega un tipo de conexión distinto del último publicado, lo publica en [conexion] y muestra el Toast:
 * con Wi-Fi, la cantidad de pedidos del día de [pedidoRepository]; con datos móviles o sin conexión, el aviso
 * correspondiente. Si es igual al último (por ejemplo, porque varios receptores recibieron el mismo cambio),
 * no hace nada, para no repetir avisos.
 *
 * Los callbacks del ciclo de vida y `onReceive` corren en el hilo principal, así que el mapa de receptores
 * no necesita sincronización.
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
