package cl.duoc.pmy2201.pizzeria

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CodigoParaNotificar
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/** Id del canal de notificaciones de la cuenta (códigos de recuperación); se crea en [PizzeriaApplication]. */
const val CANAL_CUENTA: String = "cuenta"

/**
 * Id de la notificación del código. Los pedidos usan sus ids (1 a 100 y desde 1001) y el servicio de repartos
 * [Int.MAX_VALUE], así que este valor no se repite con ellos.
 */
private const val ID_NOTIFICACION_CODIGO: Int = Int.MAX_VALUE - 1

/** Indica si la app puede publicar notificaciones: en API 33+ necesita [Manifest.permission.POST_NOTIFICATIONS]. */
fun Context.tienePermisoNotificaciones(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Publica la notificación con el código de recuperación de [codigo]; al tocarla abre la recuperación con el correo
 * y el código escritos. Un código nuevo reemplaza la notificación anterior. Sin permiso de notificaciones no hace nada.
 */
fun Context.notificarCodigoRecuperacion(codigo: CodigoParaNotificar) {
    if (!tienePermisoNotificaciones()) return
    val alTocar: PendingIntent = PendingIntent.getActivity(
        this,
        ID_NOTIFICACION_CODIGO,
        intentRecuperacionConCodigo(correo = codigo.correo, codigo = codigo.codigo),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val notificacion: Notification = NotificationCompat.Builder(this, CANAL_CUENTA)
        .setSmallIcon(R.drawable.ic_notificacion_reparto)
        .setContentTitle(getString(UiR.string.notificacion_codigo_titulo))
        .setContentText(getString(UiR.string.notificacion_codigo_texto, codigo.codigo))
        .setContentIntent(alTocar)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .build()
    NotificationManagerCompat.from(this).notify(ID_NOTIFICACION_CODIGO, notificacion)
}
