package cl.duoc.pmy2201.pizzeria

import android.Manifest
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/**
 * Servicio que simula el reparto de los pedidos En camino: tras [DURACION_REPARTO_MILLIS] avanza el pedido a
 * Entregado con [PedidoService.avanzarEstado] (su repartidor vuelve a quedar disponible) y avisa en camino,
 * próximo a entregar y entregado. Se inicia con [crearIntent]; puede llevar varios repartos a la vez y no duplica
 * el de un pedido que ya tiene uno activo.
 *
 * - **En primer plano**, para que el reparto siga aunque el operador salga de la app; a cambio muestra una
 *   notificación fija con los repartos en curso. Tipo `dataSync`, porque solo actualiza el estado de los pedidos.
 * - **[Service.START_NOT_STICKY]**: los pedidos viven en memoria, así que si el sistema mata el proceso no tiene
 *   sentido reanudar los repartos.
 * - Las esperas corren en un scope con [Dispatchers.Main], así los cambios de estado ocurren en el hilo principal,
 *   igual que desde la interfaz. Se cancela en [onDestroy].
 * - Android lo crea con su constructor vacío, así que toma [PedidoService] del contenedor de [PizzeriaApplication].
 *
 * Cada aviso de un pedido usa su id como id de notificación (reemplaza al anterior) y al tocarlo abre el pedido.
 * Sin [Manifest.permission.POST_NOTIFICATIONS] no se publican, pero el reparto se completa igual.
 *
 * Si un reparto falla, se registra con [Log.w] y se da por terminado: los demás siguen y el servicio se detiene
 * cuando no quedan.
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
     * Lanza el reparto de [idPedido] (ver [realizarReparto]). Termine bien o con error, lo quita de los repartos
     * activos y detiene el servicio si no quedan otros. La cancelación de [onDestroy] no se trata como error.
     */
    private fun iniciarReparto(idPedido: Int) {
        alcance.launch {
            try {
                realizarReparto(idPedido)
            } catch (excepcion: CancellationException) {
                throw excepcion
            } catch (excepcion: Exception) {
                Log.w(ETIQUETA_LOG, "No se pudo completar el reparto del pedido $idPedido.", excepcion)
            }
            repartosActivos.remove(idPedido)
            if (repartosActivos.isEmpty()) stopSelf() else mostrarNotificacionServicio()
        }
    }

    /**
     * Avisa que [idPedido] va en camino; tras [TiemposNotificaciones.AVISO_PROXIMO_A_ENTREGAR_MILLIS], si sigue
     * En camino, actualiza la misma notificación con "llega en unos minutos"; y tras [DURACION_REPARTO_MILLIS]
     * lo entrega y avisa si quedó entregado.
     */
    private suspend fun realizarReparto(idPedido: Int) {
        pedidoService.buscarPorId(idPedido)?.let { pedido: Pedido ->
            publicarNotificacionPedido(pedido, UiR.string.notificacion_en_camino)
        }
        delay(TiemposNotificaciones.AVISO_PROXIMO_A_ENTREGAR_MILLIS)
        pedidoService.buscarPorId(idPedido)
            ?.takeIf { pedido: Pedido -> pedido.estado == EstadoPedido.EN_CAMINO }
            ?.let { pedido: Pedido -> publicarNotificacionPedido(pedido, UiR.string.notificacion_proximo_a_entregar) }
        delay(DURACION_REPARTO_MILLIS - TiemposNotificaciones.AVISO_PROXIMO_A_ENTREGAR_MILLIS)
        val resultado: ResultadoCambioEstado = pedidoService.avanzarEstado(idPedido)
        if (resultado is ResultadoCambioEstado.Actualizado && resultado.pedido.estado == EstadoPedido.ENTREGADO) {
            publicarNotificacionPedido(resultado.pedido, UiR.string.notificacion_entregado)
        }
    }

    /**
     * Pone el servicio en primer plano con la notificación fija, o la actualiza. Usa [ServiceCompat.startForeground]
     * y no `notify`, para no depender del permiso de notificaciones.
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
     * Publica la notificación de [pedido] con el texto [idTexto] (número del pedido y cliente); al tocarla abre el
     * pedido con [alTocarAbrirPedido]. La prioridad alta la hace flotar en API < 26, donde no hay canales.
     */
    private fun publicarNotificacionPedido(pedido: Pedido, @StringRes idTexto: Int) {
        if (!tienePermisoNotificaciones()) return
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

        /** Id de la notificación fija; no se repite con los de pedido (1 a 100, y desde 1001 los combinados). */
        private const val ID_NOTIFICACION_SERVICIO: Int = Int.MAX_VALUE

        /** Etiqueta de los mensajes de registro del servicio. */
        private const val ETIQUETA_LOG: String = "EntregaService"

        /** Intent para iniciar el reparto del pedido [idPedido] con `ContextCompat.startForegroundService`. */
        fun crearIntent(contexto: Context, idPedido: Int): Intent =
            Intent(contexto, EntregaService::class.java).putExtra(EXTRA_ID_PEDIDO, idPedido)
    }
}
