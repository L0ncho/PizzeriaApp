package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.content.Intent
import cl.duoc.pmy2201.pizzeria.ui.R

/**
 * Comparte [texto] con otra app mediante un intent implícito [Intent.ACTION_SEND] de tipo `text/plain`.
 * El texto va en [Intent.EXTRA_TEXT] y [asunto] en [Intent.EXTRA_SUBJECT], que usan las apps de correo como asunto.
 *
 * A diferencia de los intents explícitos de [abrirPantalla], que nombran la Activity de destino dentro de la app,
 * este intent no indica quién lo atiende: declara una acción y un tipo de dato, y Android busca las apps
 * instaladas que lo aceptan (correo, mensajería, notas). Se envuelve en [Intent.createChooser] para que el
 * operador elija la app cada vez, con el título `compartir_elegir_app`.
 *
 * No hace falta comprobar antes con `resolveActivity`: el intent que se lanza es el del selector, que es parte
 * del sistema y siempre existe; si ninguna app acepta el envío, el mismo selector lo informa.
 */
fun Activity.compartirTexto(asunto: String, texto: String) {
    val envio: Intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
        putExtra(Intent.EXTRA_SUBJECT, asunto)
    }
    startActivity(Intent.createChooser(envio, getString(R.string.compartir_elegir_app)))
}
