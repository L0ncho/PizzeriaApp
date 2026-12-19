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
 * Application de la app. Crea el [ContenedorDependencias] una sola vez, al iniciar el proceso,
 * con los assets de la aplicación y las preferencias de cuentas ([ARCHIVO_CUENTAS]). Como la Application vive mientras viva el proceso, el contenedor
 * sobrevive a la rotación y todas las Activities y ViewModels usan las mismas instancias.
 *
 * Después de crear el contenedor lanza en segundo plano la carga de productos, inventario y repartidores.
 * Así los datos existen aunque Android abra la app directamente en una Activity distinta de Inicio
 * (por ejemplo, al restaurar la sección que estaba al frente), donde [cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel]
 * no se crea. Cuando sí se abre Inicio, el ViewModel también llama a `cargar()` para mostrar sus etapas;
 * no hay doble lectura porque `cargar()` es `@Synchronized` y no vuelve a leer los archivos si ya se cargaron.
 *
 * También crea el canal de notificaciones de repartos ([EntregaService.CANAL_REPARTOS]). Desde API 26 toda
 * notificación necesita un canal; crearlo aquí asegura que exista antes de la primera, y crearlo de nuevo
 * no cambia nada. En versiones anteriores [NotificationManagerCompat] lo ignora. De la misma forma crea el canal
 * de la cuenta ([CANAL_CUENTA]), por el que llegan los códigos de recuperación de contraseña, el de recordatorios
 * al personal ([RecordatorioPedidos.CANAL_RECORDATORIOS]) y el de promociones ([CANAL_PROMOCIONES]).
 *
 * Inicia en su scope el [RecordatorioPedidos], que avisa al personal de los pedidos que esperan pasar a preparación.
 *
 * Además crea el [MonitorConexion] y lo registra como callback del ciclo de vida de las Activities, para que
 * cada Activity visible escuche los cambios de red sin que cada una tenga que registrarlo por su cuenta.
 */
class PizzeriaApplication : Application() {

    /**
     * Scope de las tareas de fondo de la Application; vive tanto como el proceso. Usa [SupervisorJob] para que
     * una tarea que falle no cancele las demás, y [Dispatchers.IO] porque la carga lee archivos.
     */
    private val alcanceAplicacion: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Contenedor con los repositorios y servicios de la app; disponible desde [onCreate]. */
    lateinit var contenedor: ContenedorDependencias
        private set

    /** Monitor de los cambios de red con el último tipo de conexión; disponible desde [onCreate]. */
    lateinit var monitorConexion: MonitorConexion
        private set

    /** Recordatorio de pedidos pendientes al personal; se crea e inicia en [onCreate]. */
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
            contenedor.productoRepository.cargar()
            contenedor.inventarioRepository.cargar()
            contenedor.repartidorRepository.cargar()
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
     * Crea el canal de notificaciones de repartos con su nombre y descripción de strings.xml.
     *
     * La importancia es alta ([NotificationManagerCompat.IMPORTANCE_HIGH]) para que los avisos de pedido
     * (en camino, entregado) se muestren flotando sobre la pantalla (heads-up) y el operador los vea aunque
     * esté en otra app. La notificación fija del servicio usa el mismo canal, pero es silenciosa, así que no flota.
     *
     * Un canal que ya existe no cambia su importancia al crearlo de nuevo: Android conserva la que tenía (o la
     * que eligió el usuario). Para que este cambio tome efecto en un dispositivo donde el canal ya estaba creado,
     * hay que desinstalar y reinstalar la app.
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

    /**
     * Crea el canal de notificaciones de la cuenta con su nombre y descripción de strings.xml. Importancia alta para
     * que el código de recuperación se muestre flotando y el usuario lo vea sin salir de la pantalla.
     */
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

    /** Crea el canal de recordatorios al personal con su nombre y descripción de strings.xml. */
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

    /** Crea el canal de promociones al cliente con su nombre y descripción de strings.xml. */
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
