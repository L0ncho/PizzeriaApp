package cl.duoc.pmy2201.pizzeria

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/** Id del canal de promociones al cliente; se crea en [PizzeriaApplication]. */
const val CANAL_PROMOCIONES: String = "promociones"

/**
 * Id de la notificación de promoción. Los pedidos usan sus ids (1 a 100 y desde 1001), el servicio de repartos
 * [Int.MAX_VALUE] y el código de recuperación [Int.MAX_VALUE] - 1, así que este valor no se repite con ellos.
 */
internal const val ID_NOTIFICACION_PROMOCION: Int = Int.MAX_VALUE - 2

/** Publica la notificación con la promoción vigente; una nueva reemplaza a la anterior. Sin permiso no hace nada. */
fun Context.notificarPromocion() {
    if (!tienePermisoNotificaciones()) return
    val notificacion: Notification = NotificationCompat.Builder(this, CANAL_PROMOCIONES)
        .setSmallIcon(R.drawable.ic_notificacion_reparto)
        .setContentTitle(getString(R.string.app_name))
        .setContentText(getString(UiR.string.promocion_descuento))
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(this).notify(ID_NOTIFICACION_PROMOCION, notificacion)
}
