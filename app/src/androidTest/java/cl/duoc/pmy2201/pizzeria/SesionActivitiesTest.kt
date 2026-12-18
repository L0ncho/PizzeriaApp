package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas de la protección de las Activities según la sesión ([exigirRol]) y de "Cerrar sesión" ([cerrarSesion]).
 *
 * Igual que en [CuentaActivitiesTest], Espresso-Intents responde los intents con un resultado vacío para que el
 * login no se abra y la prueba solo compruebe el intent enviado. La sesión se inicia directo en el repositorio de
 * sesión y se cierra después de cada prueba, porque el contenedor se comparte entre pruebas.
 */
class SesionActivitiesTest {

    @get:Rule
    val reglaCompose: ComposeTestRule = createEmptyComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val contenedor: ContenedorDependencias =
        ApplicationProvider.getApplicationContext<PizzeriaApplication>().contenedor

    private var escenario: ActivityScenario<out Activity>? = null

    private var capturandoIntents: Boolean = false

    @Before
    fun prepararPermisos() {
        concederNotificaciones()
    }

    @After
    fun cerrar() {
        if (capturandoIntents) Intents.release()
        escenario?.close()
        cerrarSesionDePrueba()
    }

    /** Empieza a capturar intents y los responde con un resultado vacío: con [soloLogin], solo los que van al login. */
    private fun capturarIntents(soloLogin: Boolean) {
        Intents.init()
        capturandoIntents = true
        val resultado: Instrumentation.ActivityResult = Instrumentation.ActivityResult(Activity.RESULT_OK, null)
        if (soloLogin) {
            intending(hasComponent(LoginActivity::class.java.name)).respondWith(resultado)
        } else {
            intending(anyIntent()).respondWith(resultado)
        }
    }

    /** Comprueba que se envió un intent hacia [LoginActivity] que limpia la pila. */
    private fun verificarIntentAlLoginLimpiandoPila() {
        intended(
            allOf(
                hasComponent(LoginActivity::class.java.name),
                hasFlag(Intent.FLAG_ACTIVITY_NEW_TASK),
                hasFlag(Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        )
    }

    /**
     * Abre [clase] y comprueba que lleva al login. Como la Activity redirige en `onCreate`, los intents se capturan
     * antes de abrirla, y solo se responden los que van al login para no interceptar su propio lanzamiento.
     */
    private fun abrirYVerificarQueLlevaAlLogin(clase: Class<out Activity>) {
        capturarIntents(soloLogin = true)

        escenario = ActivityScenario.launch(clase)

        verificarIntentAlLoginLimpiandoPila()
    }

    @Test
    fun sinSesionAbrirPedidosActivityLlevaALogin() {
        abrirYVerificarQueLlevaAlLogin(PedidosActivity::class.java)
    }

    @Test
    fun conSesionDeClienteAbrirMainActivityLlevaALogin() {
        iniciarSesionCliente()

        abrirYVerificarQueLlevaAlLogin(MainActivity::class.java)
    }

    @Test
    fun cerrarSesionEnElMenuAbreLoginYDejaLaSesionEnNull() {
        iniciarSesionPersonal()
        escenario = ActivityScenario.launch(PedidosActivity::class.java)
        capturarIntents(soloLogin = false)

        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.descripcion_menu)).performClick()
        reglaCompose.onNodeWithText(contexto.getString(R.string.opcion_cerrar_sesion)).performClick()

        verificarIntentAlLoginLimpiandoPila()
        assertNull(contenedor.sesionRepository.sesion.value)
    }

    @Test
    fun botonCerrarSesionDelClienteAbreLoginYDejaLaSesionEnNull() {
        iniciarSesionCliente()
        escenario = ActivityScenario.launch(ClienteActivity::class.java)
        capturarIntents(soloLogin = false)

        // En pantallas chicas o en horizontal el botón queda bajo el logo, fuera de la vista.
        reglaCompose.onNodeWithText(contexto.getString(R.string.opcion_cerrar_sesion)).performScrollTo().performClick()

        verificarIntentAlLoginLimpiandoPila()
        assertNull(contenedor.sesionRepository.sesion.value)
    }
}
