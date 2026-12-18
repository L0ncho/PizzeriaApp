package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasFlag
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.ui.R
import org.hamcrest.Matchers.allOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Tiempo máximo de espera, en milisegundos, para que termine la carga inicial de Inicio (dos etapas de al menos 1 s). */
private const val ESPERA_CARGA_MILLIS: Long = 10_000L

/**
 * Pruebas de la navegación entre secciones: integran los composables de `:ui` (accesos directos de Inicio,
 * flecha de volver y menú de la barra superior) con [abrirPantalla] dentro de cada Activity real.
 *
 * Espresso-Intents responde a todo intent con un resultado vacío, así la Activity de destino no se abre y la
 * prueba solo comprueba el intent enviado: explícito hacia la Activity de la sección y con
 * [Intent.FLAG_ACTIVITY_REORDER_TO_FRONT].
 */
class NavegacionTest {

    @get:Rule
    val reglaCompose: ComposeTestRule = createEmptyComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private lateinit var escenario: ActivityScenario<out Activity>

    /**
     * Abre [clase] y después empieza a capturar intents. La Activity se lanza antes de responder los intents
     * para que Espresso-Intents no intercepte su propio lanzamiento.
     */
    private fun <A : Activity> abrirCapturandoIntents(clase: Class<A>) {
        escenario = ActivityScenario.launch(clase)
        Intents.init()
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
    }

    @Before
    fun prepararPermisos() {
        concederNotificaciones()
        iniciarSesionPersonal()
    }

    @After
    fun cerrar() {
        Intents.release()
        escenario.close()
        cerrarSesionDePrueba()
    }

    /** Espera a que Inicio termine la carga y muestre su contenido. */
    private fun esperarCargaDeInicio() {
        val tituloResumen: String = contexto.getString(R.string.titulo_resumen)
        reglaCompose.waitUntil(timeoutMillis = ESPERA_CARGA_MILLIS) {
            reglaCompose.onAllNodesWithText(tituloResumen).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Comprueba que se envió un intent explícito hacia [destino] con [Intent.FLAG_ACTIVITY_REORDER_TO_FRONT]. */
    private fun verificarIntentA(destino: Class<out Activity>) {
        intended(allOf(hasComponent(destino.name), hasFlag(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)))
    }

    /** Abre Inicio, toca el acceso directo con el título [seccion] y comprueba el intent hacia [destino]. */
    private fun tocarAccesoDirectoYVerificar(@StringRes seccion: Int, destino: Class<out Activity>) {
        abrirCapturandoIntents(MainActivity::class.java)
        esperarCargaDeInicio()

        // En pantallas chicas los accesos directos pueden quedar bajo el logo y los textos, fuera de la vista.
        reglaCompose.onNodeWithText(contexto.getString(seccion)).performScrollTo().performClick()

        verificarIntentA(destino)
    }

    @Test
    fun accesoDirectoNuevoPedidoEnviaIntentANuevoPedidoActivity() {
        tocarAccesoDirectoYVerificar(R.string.seccion_nuevo_pedido, NuevoPedidoActivity::class.java)
    }

    @Test
    fun accesoDirectoPedidosEnviaIntentAPedidosActivity() {
        tocarAccesoDirectoYVerificar(R.string.seccion_pedidos, PedidosActivity::class.java)
    }

    @Test
    fun accesoDirectoClientesEnviaIntentAClientesActivity() {
        tocarAccesoDirectoYVerificar(R.string.seccion_clientes, ClientesActivity::class.java)
    }

    @Test
    fun accesoDirectoRepartidoresEnviaIntentARepartidoresActivity() {
        tocarAccesoDirectoYVerificar(R.string.seccion_repartidores, RepartidoresActivity::class.java)
    }

    @Test
    fun accesoDirectoProductosEnviaIntentAProductosActivity() {
        tocarAccesoDirectoYVerificar(R.string.seccion_productos, ProductosActivity::class.java)
    }

    @Test
    fun flechaDeVolverEnPedidosEnviaIntentAMainActivity() {
        abrirCapturandoIntents(PedidosActivity::class.java)

        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.descripcion_volver)).performClick()

        verificarIntentA(MainActivity::class.java)
    }

    @Test
    fun elegirClientesEnElMenuDePedidosEnviaIntentAClientesActivity() {
        abrirCapturandoIntents(PedidosActivity::class.java)

        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.descripcion_menu)).performClick()
        reglaCompose.onNodeWithText(contexto.getString(R.string.seccion_clientes)).performClick()

        verificarIntentA(ClientesActivity::class.java)
    }
}
