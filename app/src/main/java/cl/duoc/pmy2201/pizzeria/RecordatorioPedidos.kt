package cl.duoc.pmy2201.pizzeria

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import cl.duoc.pmy2201.pizzeria.data.SesionRepository
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/**
 * Recuerda al personal los pedidos que siguen en Recepcionado más de
 * [TiemposNotificaciones.MINUTOS_ESPERA_PREPARACION] minutos, con una notificación por pedido que, al tocarla,
 * abre ese pedido. Cada pedido se avisa una sola vez. La hora actual sale de [reloj], en milisegundos.
 */
class RecordatorioPedidos(
    private val contexto: Context,
    private val pedidoService: PedidoService,
    private val sesionRepository: SesionRepository,
    private val reloj: () -> Long
) {

    /** Ids de los pedidos ya avisados. */
    private val avisados: MutableSet<Int> = mutableSetOf()

    /** Lanza en [alcance] la revisión periódica, cada [TiemposNotificaciones.INTERVALO_RECORDATORIO_MILLIS]. */
    fun iniciar(alcance: CoroutineScope): Job = alcance.launch {
        while (true) {
            revisar()
            delay(TiemposNotificaciones.INTERVALO_RECORDATORIO_MILLIS)
        }
    }

    /**
     * Notifica los pedidos pendientes que aún no se avisaron. Sin sesión del personal o sin permiso de
     * notificaciones no hace nada ni marca pedidos, para avisarlos cuando sí se pueda.
     */
    @Synchronized
    fun revisar() {
        if (sesionRepository.sesion.value?.rol != Rol.PERSONAL) return
        if (!contexto.tienePermisoNotificaciones()) return
        pedidoService
            .pedidosEsperandoPreparacion(ahora = reloj(), minutos = TiemposNotificaciones.MINUTOS_ESPERA_PREPARACION)
            .filter { pedido: Pedido -> pedido.idPedido !in avisados }
            .forEach { pedido: Pedido ->
                notificar(pedido)
                avisados.add(pedido.idPedido)
            }
    }

    /**
     * Publica el recordatorio de [pedido] con el tag [TAG_RECORDATORIO], para no reemplazar la notificación de
     * reparto del mismo pedido, que usa el mismo id.
     */
    private fun notificar(pedido: Pedido) {
        val notificacion: Notification = NotificationCompat.Builder(contexto, CANAL_RECORDATORIOS)
            .setSmallIcon(R.drawable.ic_notificacion_reparto)
            .setContentTitle(contexto.getString(R.string.app_name))
            .setContentText(contexto.getString(UiR.string.notificacion_recordatorio, pedido.idPedido))
            .setContentIntent(contexto.alTocarAbrirPedido(pedido.idPedido))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(contexto).notify(TAG_RECORDATORIO, pedido.idPedido, notificacion)
    }

    companion object {
        /** Id del canal de recordatorios al personal; el canal se crea en [PizzeriaApplication]. */
        const val CANAL_RECORDATORIOS: String = "recordatorios"

        /** Tag de las notificaciones de recordatorio; su id es el del pedido. */
        const val TAG_RECORDATORIO: String = "recordatorio"
    }
}
