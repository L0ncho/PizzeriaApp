package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.service.AutenticacionService
import cl.duoc.pmy2201.pizzeria.service.CampoLogin
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.AvisoLogin
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CampoCuenta
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoLogin
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ModoLogin
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Prueba solo la vista del login: recibe un [EstadoLogin] fijo y registra los eventos que avisa.
 * El modo, los avisos y la limpieza de campos son de `LoginViewModel` y se prueban en `LoginViewModelTest`.
 */
class PantallaLoginTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private var vecesIngresar: Int = 0
    private var vecesIrARegistro: Int = 0
    private var vecesIrARecuperar: Int = 0
    private val camposSinFoco: MutableList<CampoCuenta> = mutableListOf()

    private fun mostrarLogin(estado: EstadoLogin) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaLogin(
                    estado = estado,
                    onCambiarCorreo = { _: String -> },
                    onCambiarContrasena = { _: String -> },
                    onCambiarConfirmacion = { _: String -> },
                    onIngresar = { vecesIngresar++ },
                    onConfigurar = {},
                    onIrARegistro = { vecesIrARegistro++ },
                    onIrARecuperar = { vecesIrARecuperar++ },
                    onPerderFoco = { campo: CampoCuenta -> camposSinFoco.add(campo) }
                )
            }
        }
    }

    /** Nodo con el texto [id] de strings.xml, desplazándose hasta él. */
    private fun nodo(@StringRes id: Int, vararg argumentos: Any): SemanticsNodeInteraction =
        reglaCompose.onNodeWithText(contexto.getString(id, *argumentos)).performScrollTo()

    /**
     * Cierra el teclado antes de verificar nodos. En una pantalla chica en horizontal el teclado ocupa toda la
     * pantalla (modo de extracción) y tapa el formulario, así que los textos quedarían como no visibles.
     */
    private fun cerrarTeclado() {
        Espresso.closeSoftKeyboard()
    }

    @Test
    fun modoConfiguracionMuestraExplicacionConCorreoDelAdministradorYGuardarContrasena() {
        mostrarLogin(EstadoLogin(modo = ModoLogin.CONFIGURACION_INICIAL))

        nodo(R.string.titulo_configuracion_inicial).assertIsDisplayed()
        nodo(R.string.texto_configuracion_inicial, AutenticacionService.CORREO_ADMINISTRADOR).assertIsDisplayed()
        nodo(R.string.campo_contrasena).assertIsDisplayed()
        nodo(R.string.campo_confirmar_contrasena).assertIsDisplayed()
        nodo(R.string.boton_guardar_contrasena).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_ingresar)).assertDoesNotExist()
    }

    @Test
    fun modoIngresoMuestraCorreoContrasenaYSusBotones() {
        mostrarLogin(EstadoLogin(modo = ModoLogin.INGRESO))

        nodo(R.string.titulo_iniciar_sesion).assertIsDisplayed()
        nodo(R.string.campo_correo_cuenta).assertIsDisplayed()
        nodo(R.string.campo_contrasena).assertIsDisplayed()
        nodo(R.string.boton_ingresar).assertIsDisplayed()
        nodo(R.string.boton_olvidaste_contrasena).assertIsDisplayed()
        nodo(R.string.boton_registrate).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_guardar_contrasena)).assertDoesNotExist()
    }

    @Test
    fun camposVaciosMuestranSusAvisos() {
        mostrarLogin(EstadoLogin(camposVacios = setOf(CampoLogin.CORREO, CampoLogin.CONTRASENA)))

        nodo(R.string.error_correo_vacio).assertIsDisplayed()
        nodo(R.string.error_contrasena_vacia).assertIsDisplayed()
    }

    @Test
    fun avisoIncorrectoSeMuestra() {
        mostrarLogin(EstadoLogin(correo = "ana@example.com", aviso = AvisoLogin.Incorrecto))

        nodo(R.string.aviso_incorrecto).assertIsDisplayed()
    }

    @Test
    fun avisoBloqueadaMuestraLosMinutos() {
        mostrarLogin(EstadoLogin(correo = "ana@example.com", aviso = AvisoLogin.Bloqueada(minutosRestantes = 4)))

        nodo(R.string.aviso_bloqueada, 4).assertIsDisplayed()
    }

    @Test
    fun mostrarYOcultarCambiaElTextoDelBoton() {
        mostrarLogin(EstadoLogin())

        nodo(R.string.boton_mostrar).performClick()
        cerrarTeclado()

        nodo(R.string.boton_ocultar).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_mostrar)).assertDoesNotExist()

        nodo(R.string.boton_ocultar).performClick()
        cerrarTeclado()

        nodo(R.string.boton_mostrar).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_ocultar)).assertDoesNotExist()
    }

    @Test
    fun enConfiguracionSalirDeUnCampoAvisaOnPerderFocoConEseCampo() {
        mostrarLogin(EstadoLogin(modo = ModoLogin.CONFIGURACION_INICIAL))

        nodo(R.string.campo_contrasena).performClick()
        nodo(R.string.campo_confirmar_contrasena).performClick()
        cerrarTeclado()

        assertEquals(listOf(CampoCuenta.CONTRASENA), camposSinFoco)
    }

    @Test
    fun ingresarAvisaOnIngresar() {
        mostrarLogin(EstadoLogin())

        nodo(R.string.boton_ingresar).performClick()

        assertEquals(1, vecesIngresar)
    }

    @Test
    fun registrateAvisaOnIrARegistro() {
        mostrarLogin(EstadoLogin())

        nodo(R.string.boton_registrate).performClick()

        assertEquals(1, vecesIrARegistro)
    }

    @Test
    fun olvidasteTuContrasenaAvisaOnIrARecuperar() {
        mostrarLogin(EstadoLogin())

        nodo(R.string.boton_olvidaste_contrasena).performClick()

        assertEquals(1, vecesIrARecuperar)
    }
}
