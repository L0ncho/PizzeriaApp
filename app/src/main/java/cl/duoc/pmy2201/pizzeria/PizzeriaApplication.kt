package cl.duoc.pmy2201.pizzeria

import android.app.Application
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import cl.duoc.pmy2201.pizzeria.ui.R as UiR
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application de la app. Crea el [ContenedorDependencias] una sola vez, con los assets y las preferencias de
 * cuentas; como vive mientras vive el proceso, sobrevive a la rotación y todas las Activities usan las mismas
 * instancias.
 *
 * Al iniciar también:
 * - Lanza en segundo plano la carga de los CSV, para que los datos existan aunque nunca se abra Inicio (el cliente,
 *   un enlace o una sección restaurada). Si Inicio también carga, no hay doble lectura: `cargar()` es `@Synchronized`
 *   y no relee los archivos.
 * - Crea los canales de notificaciones: repartos, cuenta, recordatorios y promociones.
 * - Registra [MonitorConexion] como callback del ciclo de vida, para que cada Activity visible escuche la red.
 * - Inicia [RecordatorioPedidos].
 */
class PizzeriaApplication : Application() {

    /**
     * Scope de las tareas de fondo; vive tanto como el proceso. Con [SupervisorJob], una tarea que falla no cancela
     * las demás; [Dispatchers.IO] porque la carga lee archivos.
     */
    private val alcanceAplicacion: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Contenedor con los repositorios y servicios de la app; disponible desde [onCreate]. */
    lateinit var contenedor: ContenedorDependencias
        private set

    /** Monitor de los cambios de red con el último tipo de conexión; disponible desde [onCreate]. */
    lateinit var monitorConexion: MonitorConexion
        private set

    /** Recordatorio al personal de los pedidos que esperan pasar a preparación. */
    private lateinit var recordatorioPedidos: RecordatorioPedidos

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorDependencias(
            assetManager = applicationContext.assets,
            preferenciasCuentas = getSharedPreferences(ARCHIVO_CUENTAS, MODE_PRIVATE)
        )
        monitorConexion = MonitorConexion(contenedor.pedidoRepository)
        registerActivityLifecycleCallbacks(monitorConexion)
        crearCanalRepartos()
        crearCanalCuenta()
        crearCanalRecordatorios()
        crearCanalPromociones()
        alcanceAplicacion.launch {
            contenedor.cargaDatosService.cargar()
        }
        recordatorioPedidos = RecordatorioPedidos(
            contexto = this,
            pedidoService = contenedor.pedidoService,
            sesionRepository = contenedor.sesionRepository,
            reloj = System::currentTimeMillis
        )
        recordatorioPedidos.iniciar(alcanceAplicacion)
    }

    /**
     * Crea el canal de repartos con importancia alta, para que los avisos de pedido floten sobre la pantalla
     * y el operador los vea aunque esté en otra app. La notificación fija del servicio usa el mismo canal, pero es
     * silenciosa.
     */
    private fun crearCanalRepartos() {
        val canal: NotificationChannelCompat = NotificationChannelCompat.Builder(
            EntregaService.CANAL_REPARTOS,
            NotificationManagerCompat.IMPORTANCE_HIGH
        )
            .setName(getString(UiR.string.canal_repartos_nombre))
            .setDescription(getString(UiR.string.canal_repartos_descripcion))
            .build()
        NotificationManagerCompat.from(this).createNotificationChannel(canal)
    }

    /** Crea el canal de la cuenta con importancia alta, para que el código de recuperación flote sobre la pantalla. */
    private fun crearCanalCuenta() {
        val canal: NotificationChannelCompat = NotificationChannelCompat.Builder(
            CANAL_CUENTA,
            NotificationManagerCompat.IMPORTANCE_HIGH
        )
            .setName(getString(UiR.string.canal_cuenta_nombre))
            .setDescription(getString(UiR.string.canal_cuenta_descripcion))
            .build()
        NotificationManagerCompat.from(this).createNotificationChannel(canal)
    }

    /** Crea el canal de recordatorios al personal. */
    private fun crearCanalRecordatorios() {
        val canal: NotificationChannelCompat = NotificationChannelCompat.Builder(
            RecordatorioPedidos.CANAL_RECORDATORIOS,
            NotificationManagerCompat.IMPORTANCE_DEFAULT
        )
            .setName(getString(UiR.string.canal_recordatorios_nombre))
            .setDescription(getString(UiR.string.canal_recordatorios_descripcion))
            .build()
        NotificationManagerCompat.from(this).createNotificationChannel(canal)
    }

    /** Crea el canal de promociones al cliente. */
    private fun crearCanalPromociones() {
        val canal: NotificationChannelCompat = NotificationChannelCompat.Builder(
            CANAL_PROMOCIONES,
            NotificationManagerCompat.IMPORTANCE_DEFAULT
        )
            .setName(getString(UiR.string.canal_promociones_nombre))
            .setDescription(getString(UiR.string.canal_promociones_descripcion))
            .build()
        NotificationManagerCompat.from(this).createNotificationChannel(canal)
    }

    companion object {

        /** Nombre del archivo de preferencias donde se guardan las cuentas de acceso. */
        private const val ARCHIVO_CUENTAS: String = "cuentas"
    }
}
