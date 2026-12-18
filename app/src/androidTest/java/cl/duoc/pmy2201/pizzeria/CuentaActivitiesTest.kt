package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.service.AutenticacionService
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoRecuperacion
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PasoRecuperacion
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RecuperacionViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Contraseña con que se configura el administrador si el dispositivo aún no lo tiene. */
private const val CONTRASENA_ADMINISTRADOR_PRUEBA: String = "prueba1234"

/**
 * Pruebas de las Activities de cuenta: el login como entrada, la navegación según el rol de la sesión, los accesos
 * a registro y recuperación, y el intent con que la notificación del código abre la recuperación.
 *
 * Igual que en [NavegacionTest], Espresso-Intents responde los intents con un resultado vacío para que la Activity de
 * destino no se abra y la prueba solo compruebe el intent enviado. La sesión se inicia directo en el repositorio de
 * sesión, sin guardar cuentas, y se cierra después de cada prueba porque el contenedor se comparte entre pruebas.
 */
class CuentaActivitiesTest {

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
        contenedor.sesionRepository.cerrar()
    }

    /** Retorna una cuenta con [rol] solo para iniciar la sesión; no se guarda en el repositorio de cuentas. */
    private fun cuentaDePrueba(rol: Rol): Cuenta =
        Cuenta(correo = "sesion.prueba@example.com", rol = rol, sal = "", hash = "")

    /**
     * Abre [LoginActivity] con una sesión de [rol] y comprueba el intent hacia [destino]. Como el login navega en
     * `onCreate`, los intents se capturan antes de abrirlo, y solo se responden los que van a [destino] para no
     * interceptar el lanzamiento del propio login.
     */
    private fun abrirConSesionYVerificar(rol: Rol, destino: Class<out Activity>) {
        contenedor.sesionRepository.iniciar(cuentaDePrueba(rol))
        Intents.init()
        capturandoIntents = true
        intending(hasComponent(destino.name)).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))

        escenario = ActivityScenario.launch(LoginActivity::class.java)

        intended(hasComponent(destino.name))
    }

    /**
     * Abre [LoginActivity] en modo ingreso, toca el botón [boton] y comprueba el intent hacia [destino].
     * El modo ingreso necesita al administrador: si el dispositivo no lo tiene, se configura con
     * [CONTRASENA_ADMINISTRADOR_PRUEBA]; si ya existe, no se modifica.
     */
    private fun tocarEnLoginYVerificar(@StringRes boton: Int, destino: Class<out Activity>) {
        val autenticacionService: AutenticacionService = contenedor.autenticacionService
        if (autenticacionService.requiereConfiguracionInicial()) {
            autenticacionService.configurarAdministrador(
                contrasena = CONTRASENA_ADMINISTRADOR_PRUEBA,
                confirmacion = CONTRASENA_ADMINISTRADOR_PRUEBA
            )
        }
        escenario = ActivityScenario.launch(LoginActivity::class.java)
        Intents.init()
        capturandoIntents = true
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))

        // En pantallas chicas o en horizontal los botones quedan bajo el formulario, fuera de la vista.
        reglaCompose.onNodeWithText(contexto.getString(boton)).performScrollTo().performClick()

        intended(hasComponent(destino.name))
    }

    @Test
    fun elLauncherEsLoginActivity() {
        val lanzador: Intent? = contexto.packageManager.getLaunchIntentForPackage(contexto.packageName)

        assertEquals(LoginActivity::class.java.name, lanzador?.component?.className)
    }

    @Test
    fun conSesionPersonalAbreMainActivity() {
        abrirConSesionYVerificar(Rol.PERSONAL, MainActivity::class.java)
    }

    @Test
    fun conSesionClienteAbreClienteActivity() {
        abrirConSesionYVerificar(Rol.CLIENTE, ClienteActivity::class.java)
    }

    @Test
    fun registrateAbreCrearCuentaActivity() {
        tocarEnLoginYVerificar(R.string.boton_registrate, CrearCuentaActivity::class.java)
    }

    @Test
    fun olvidasteTuContrasenaAbreRecuperacionActivity() {
        tocarEnLoginYVerificar(R.string.boton_olvidaste_contrasena, RecuperacionActivity::class.java)
    }

    @Test
    fun intentDeLaNotificacionAbreRecuperacionConCorreoYCodigo() {
        val correo: String = "ana@example.com"
        val codigo: String = "123456"

        ActivityScenario.launch<RecuperacionActivity>(contexto.intentRecuperacionConCodigo(correo, codigo)).use {
            escenarioRecuperacion: ActivityScenario<RecuperacionActivity> ->
            reglaCompose.onNodeWithText(contexto.getString(R.string.campo_codigo)).performScrollTo().assertIsDisplayed()
            reglaCompose.onNodeWithText(codigo).performScrollTo().assertIsDisplayed()

            escenarioRecuperacion.onActivity { actividad: RecuperacionActivity ->
                val estado: EstadoRecuperacion? =
                    ViewModelProvider(actividad)[RecuperacionViewModel::class.java].estado.value
                assertNotNull(estado)
                assertEquals(PasoRecuperacion.RESTABLECER, estado?.paso)
                assertEquals(correo, estado?.correo)
                assertEquals(codigo, estado?.codigo)
            }
        }
    }
}
