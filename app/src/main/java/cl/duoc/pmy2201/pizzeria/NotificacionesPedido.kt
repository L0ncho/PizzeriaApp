package cl.duoc.pmy2201.pizzeria

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Acción de las notificaciones de un pedido: abre el pedido [idPedido] con el enlace `pizzeria://pedido/{id}`
 * del intent filter de [PedidosActivity].
 */
fun Context.alTocarAbrirPedido(idPedido: Int): PendingIntent {
    val abrirPedido: Intent = Intent(Intent.ACTION_VIEW, Uri.parse("pizzeria://pedido/$idPedido"))
        .setPackage(packageName)
    return PendingIntent.getActivity(
        this,
        idPedido,
        abrirPedido,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}
