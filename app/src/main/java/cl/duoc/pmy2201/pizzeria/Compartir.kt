package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.content.Intent
import cl.duoc.pmy2201.pizzeria.ui.R

/**
 * Comparte [texto] con otra app mediante el intent implícito [Intent.ACTION_SEND] de tipo `text/plain`, con
 * [asunto] para las apps de correo. Va dentro de [Intent.createChooser], para que el operador elija la app cada vez.
 * No se revisa antes con `resolveActivity` porque el selector es del sistema y siempre existe; si ninguna app acepta
 * el envío, el selector lo informa.
 */
fun Activity.compartirTexto(asunto: String, texto: String) {
    val envio: Intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
        putExtra(Intent.EXTRA_SUBJECT, asunto)
    }
    startActivity(Intent.createChooser(envio, getString(R.string.compartir_elegir_app)))
}
