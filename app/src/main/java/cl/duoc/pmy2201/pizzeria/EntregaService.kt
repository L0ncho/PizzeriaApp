package cl.duoc.pmy2201.pizzeria

import android.Manifest
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/**
 * Servicio que simula el reparto de los pedidos En camino: espera [DURACION_REPARTO_MILLIS], avanza el pedido
 * a Entregado con [PedidoService.avanzarEstado] (su repartidor vuelve a quedar disponible) y avisa con notificaciones:
 * en camino, próximo a entregar (a los [TiemposNotificaciones.AVISO_PROXIMO_A_ENTREGAR_MILLIS]) y entregado.
 * Se inicia con [crearIntent], que lleva el id del pedido en [EXTRA_ID_PEDIDO]. Si ese pedido ya tiene un reparto
 * activo, no se crea otro. Puede llevar varios repartos a la vez.
 *
 * Es un servicio en primer plano (foreground) para que el reparto siga aunque el operador salga de la app:
 * un servicio en segundo plano común puede ser detenido por el sistema en cualquier momento. A cambio, Android
 * exige mostrar una notificación fija mientras corre, que indica cuántos repartos hay en curso.
 * El tipo es `dataSync` porque el servicio solo actualiza datos de la app (el estado de los pedidos), sin usar
 * ubicación, cámara ni otro recurso con un tipo propio; desde Android 14 todo servicio en primer plano declara
 * un tipo.
 *
 * Los pedidos viven solo en memoria: si el sistema mata el proceso, se pierden los pedidos y los repartos
 * pendientes, que no se reanudan. Por eso `onStartCommand` retorna [Service.START_NOT_STICKY].
 *
 * Las esperas corren en un scope propio con [Dispatchers.Main]: `delay` no bloquea el hilo, y los cambios
 * de estado se hacen en el hilo principal, igual que desde la interfaz. El scope se cancela en [onDestroy].
 *
 * Android crea el servicio con su constructor vacío, así que no puede recibir dependencias por constructor:
 * igual que las Activities, toma [PedidoService] del [ContenedorDependencias] de [PizzeriaApplication].
 *
 * Las notificaciones de cada pedido usan el id del pedido como id de notificación (cada aviso reemplaza al anterior)
 * y, al tocarlas, abren ese pedido con [alTocarAbrirPedido]. Si en API 33+
 * no está concedido [Manifest.permission.POST_NOTIFICATIONS], no se publican, pero el reparto se completa igual.
 */
class EntregaService : Service() {

    private val alcance: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Ids de los pedidos con reparto en curso. Solo se modifica en el hilo principal. */
    private val repartosActivos: MutableSet<Int> = mutableSetOf()

    private val pedidoService: PedidoService
        get() = (application as PizzeriaApplication).contenedor.pedidoService

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val idPedido: Int = intent?.getIntExtra(EXTRA_ID_PEDIDO, 0) ?: 0
        val esNuevo: Boolean = idPedido > 0 && repartosActivos.add(idPedido)

        // startForegroundService exige llamar a startForeground en cada inicio, aunque no se cree un reparto.
        mostrarNotificacionServicio()

        if (esNuevo) {
            iniciarReparto(idPedido)
        } else if (repartosActivos.isEmpty()) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        alcance.cancel()
        super.onDestroy()
    }

    /**
     * Avisa que [idPedido] va en camino; tras [TiemposNotificaciones.AVISO_PROXIMO_A_ENTREGAR_MILLIS], si sigue
     * En camino, actualiza la misma notificación con "llega en unos minutos"; y tras [DURACION_REPARTO_MILLIS]
     * lo entrega y avisa si quedó entregado.
     */
    private fun iniciarReparto(idPedido: Int) {
        pedidoService.buscarPorId(idPedido)?.let { pedido: Pedido ->
            publicarNotificacionPedido(pedido, UiR.string.notificacion_en_camino)
        }
        alcance.launch {
            delay(TiemposNotificaciones.AVISO_PROXIMO_A_ENTREGAR_MILLIS)
            pedidoService.buscarPorId(idPedido)
                ?.takeIf { pedido: Pedido -> pedido.estado == EstadoPedido.EN_CAMINO }
                ?.let { pedido: Pedido -> publicarNotificacionPedido(pedido, UiR.string.notificacion_proximo_a_entregar) }
            delay(DURACION_REPARTO_MILLIS - TiemposNotificaciones.AVISO_PROXIMO_A_ENTREGAR_MILLIS)
            val resultado: ResultadoCambioEstado = pedidoService.avanzarEstado(idPedido)
            if (resultado is ResultadoCambioEstado.Actualizado && resultado.pedido.estado == EstadoPedido.ENTREGADO) {
                publicarNotificacionPedido(resultado.pedido, UiR.string.notificacion_entregado)
            }
            repartosActivos.remove(idPedido)
            if (repartosActivos.isEmpty()) stopSelf() else mostrarNotificacionServicio()
        }
    }

    /**
     * Pone el servicio en primer plano con la notificación fija, o la actualiza si ya lo estaba. Se actualiza con
     * [ServiceCompat.startForeground] y no con `notify`, para que no dependa del permiso de notificaciones.
     */
    private fun mostrarNotificacionServicio() {
        val notificacion: Notification = NotificationCompat.Builder(this, CANAL_REPARTOS)
            .setSmallIcon(R.drawable.ic_notificacion_reparto)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(UiR.string.notificacion_servicio, repartosActivos.size))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()
        ServiceCompat.startForeground(
            this,
            ID_NOTIFICACION_SERVICIO,
            notificacion,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

    /**
     * Publica la notificación de [pedido] con el texto [idTexto] (número del pedido y nombre del cliente).
     * Al tocarla abre el pedido con su enlace. No hace nada si en API 33+ falta el permiso de notificaciones.
     *
     * Usa prioridad alta para que se muestre flotando (heads-up) en API < 26, donde no hay canales; desde API 26
     * eso lo define la importancia alta del canal [CANAL_REPARTOS] y la prioridad se ignora.
     */
    private fun publicarNotificacionPedido(pedido: Pedido, @StringRes idTexto: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val notificacion: Notification = NotificationCompat.Builder(this, CANAL_REPARTOS)
            .setSmallIcon(R.drawable.ic_notificacion_reparto)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(idTexto, pedido.idPedido, pedido.cliente.nombre))
            .setContentIntent(alTocarAbrirPedido(pedido.idPedido))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(this).notify(pedido.idPedido, notificacion)
    }

    companion object {
        /** Tiempo de reparto simulado, en milisegundos, desde que el pedido sale a reparto hasta que se entrega. */
        const val DURACION_REPARTO_MILLIS: Long = 30_000L

        /** Id del canal de notificaciones de repartos; el canal se crea en [PizzeriaApplication]. */
        const val CANAL_REPARTOS: String = "repartos"

        /** Extra del intent con el id del pedido que sale a reparto. */
        const val EXTRA_ID_PEDIDO: String = "cl.duoc.pmy2201.pizzeria.extra.ID_PEDIDO"

        /**
         * Id de la notificación fija del servicio. Las de pedido usan el id del pedido (1 a 100, y desde 1001
         * los combinados), así que este valor no se repite con ellas.
         */
        private const val ID_NOTIFICACION_SERVICIO: Int = Int.MAX_VALUE

        /** Intent para iniciar el reparto del pedido [idPedido] con `ContextCompat.startForegroundService`. */
        fun crearIntent(contexto: Context, idPedido: Int): Intent =
            Intent(contexto, EntregaService::class.java).putExtra(EXTRA_ID_PEDIDO, idPedido)
    }
}
