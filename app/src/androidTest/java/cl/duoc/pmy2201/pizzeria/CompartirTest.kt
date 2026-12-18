package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.ui.R
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Rule

/**
 * Prueba de [compartirTexto] desde la Activity real de Pedidos.
 *
 * El pedido se registra directo con [registrarPedido], en el contenedor que se comparte con las demás pruebas
 * del proceso, por eso el cliente lleva un nombre único ([nombreUnico]). Espresso-Intents responde a todo
 * intent con un resultado vacío, así el selector del sistema no se abre y la prueba solo revisa el intent enviado.
 */
class CompartirTest {

    @get:Rule
    val reglaCompose: ComposeTestRule = createEmptyComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private lateinit var escenario: ActivityScenario<PedidosActivity>

    @Before
    fun iniciarSesion() {
        iniciarSesionPersonal()
    }

    @After
    fun cerrar() {
        Intents.release()
        escenario.close()
        cerrarSesionDePrueba()
    }

    @Test
    fun tocarCompartirEnPedidosEnviaElSelectorConElTextoDelPedido() {
        val nombre: String = nombreUnico()
        val pedido: Pedido = registrarPedido(nombre)
        val asunto: String = contexto.getString(R.string.compartir_titulo, pedido.idPedido)

        escenario = ActivityScenario.launch(PedidosActivity::class.java)
        Intents.init()
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))

        // El botón Compartir y el nombre del cliente son hermanos dentro de la tarjeta del pedido.
        val compartirDelPedido: SemanticsMatcher =
            hasText(contexto.getString(R.string.boton_compartir)) and hasAnySibling(hasText(nombre))
        // Otras pruebas del proceso también registran pedidos y este queda al final de la lista perezosa:
        // fuera de la vista su tarjeta no está compuesta, así que primero se desplaza la lista hasta ella.
        reglaCompose.onNode(hasScrollAction()).performScrollToNode(hasText(nombre))
        reglaCompose.onNode(compartirDelPedido).performScrollTo().performClick()

        intended(
            allOf(
                hasAction(Intent.ACTION_CHOOSER),
                hasExtra(
                    Intent.EXTRA_INTENT,
                    allOf(
                        hasAction(Intent.ACTION_SEND),
                        hasType("text/plain"),
                        hasExtra(Intent.EXTRA_TEXT, containsString(nombre)),
                        hasExtra(Intent.EXTRA_SUBJECT, asunto)
                    )
                )
            )
        )
    }
}
