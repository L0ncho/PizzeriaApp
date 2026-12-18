package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CampoCuenta
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoRecuperacion
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PasoRecuperacion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Prueba solo la vista de recuperación: recibe un [EstadoRecuperacion] fijo y revisa lo que muestra cada paso.
 * Los pasos y el código los decide `RecuperacionViewModel` y se prueban en `RecuperacionViewModelTest`.
 */
class PantallaRecuperacionTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Estado que muestra la pantalla; cambiarlo recompone sin volver a llamar a `setContent`. */
    private var estado: EstadoRecuperacion by mutableStateOf(EstadoRecuperacion())

    private val camposSinFoco: MutableList<CampoCuenta> = mutableListOf()

    private fun mostrarRecuperacion(estadoInicial: EstadoRecuperacion) {
        estado = estadoInicial
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaRecuperacion(
                    estado = estado,
                    onCambiarCorreo = { _: String -> },
                    onCambiarCodigo = { _: String -> },
                    onCambiarNueva = { _: String -> },
                    onCambiarConfirmacion = { _: String -> },
                    onSolicitarCodigo = {},
                    onRestablecer = {},
                    onVolverASolicitar = {},
                    onVolverAlLogin = {},
                    onPerderFoco = { campo: CampoCuenta -> camposSinFoco.add(campo) }
                )
            }
        }
    }

    /** Nodo con el texto [id] de strings.xml, desplazándose hasta él. */
    private fun nodo(@StringRes id: Int): SemanticsNodeInteraction =
        reglaCompose.onNodeWithText(contexto.getString(id)).performScrollTo()

    @Test
    fun pasoSolicitarMuestraExplicacionCorreoYEnviarCodigo() {
        mostrarRecuperacion(EstadoRecuperacion())

        nodo(R.string.titulo_recuperar_contrasena).assertIsDisplayed()
        nodo(R.string.texto_solicitar_codigo).assertIsDisplayed()
        nodo(R.string.campo_correo_cuenta).assertIsDisplayed()
        nodo(R.string.boton_enviar_codigo).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.campo_codigo)).assertDoesNotExist()
        reglaCompose.onNodeWithText(contexto.getString(R.string.aviso_codigo_enviado)).assertDoesNotExist()
    }

    @Test
    fun pasoRestablecerMuestraAvisoDeCodigoEnviadoYSusCampos() {
        mostrarRecuperacion(
            EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = "ana@example.com", codigoEnviado = true)
        )

        nodo(R.string.aviso_codigo_enviado).assertIsDisplayed()
        nodo(R.string.campo_codigo).assertIsDisplayed()
        nodo(R.string.campo_nueva_contrasena).assertIsDisplayed()
        nodo(R.string.campo_confirmar_contrasena).assertIsDisplayed()
        nodo(R.string.boton_cambiar_contrasena).assertIsDisplayed()
        nodo(R.string.boton_pedir_otro_codigo).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_enviar_codigo)).assertDoesNotExist()
    }

    @Test
    fun pasoRestablecerSinCodigoEnviadoNoMuestraElAviso() {
        mostrarRecuperacion(
            EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = "ana@example.com", codigo = "123456")
        )

        nodo(R.string.campo_codigo).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.aviso_codigo_enviado)).assertDoesNotExist()
    }

    @Test
    fun enRestablecerSalirDeUnCampoAvisaOnPerderFocoConEseCampo() {
        mostrarRecuperacion(EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = "ana@example.com"))

        nodo(R.string.campo_codigo).performClick()
        nodo(R.string.campo_nueva_contrasena).performClick()
        Espresso.closeSoftKeyboard()

        assertEquals(listOf(CampoCuenta.CODIGO), camposSinFoco)
    }

    @Test
    fun volverAIniciarSesionSeMuestraEnAmbosPasos() {
        mostrarRecuperacion(EstadoRecuperacion())

        nodo(R.string.boton_volver_iniciar_sesion).assertIsDisplayed()

        estado = EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = "ana@example.com", codigoEnviado = true)
        reglaCompose.waitForIdle()

        nodo(R.string.campo_codigo).assertIsDisplayed()
        nodo(R.string.boton_volver_iniciar_sesion).assertIsDisplayed()
    }
}
