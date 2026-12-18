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
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CampoCuenta
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoCrearCuenta
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Prueba solo la vista de crear cuenta: recibe un [EstadoCrearCuenta] fijo con errores y revisa que cada campo
 * muestre el suyo. Los errores los decide `AutenticacionService` y se prueban en `CrearCuentaViewModelTest`.
 */
class PantallaCrearCuentaTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val camposSinFoco: MutableList<CampoCuenta> = mutableListOf()

    private fun mostrarCrearCuenta(estado: EstadoCrearCuenta) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaCrearCuenta(
                    estado = estado,
                    onCambiarNombre = { _: String -> },
                    onCambiarTelefono = { _: String -> },
                    onCambiarCorreo = { _: String -> },
                    onCambiarDireccion = { _: String -> },
                    onCambiarContrasena = { _: String -> },
                    onCambiarConfirmacion = { _: String -> },
                    onCrear = {},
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
    fun muestraElErrorDeCadaCampo() {
        mostrarCrearCuenta(
            EstadoCrearCuenta(
                errores = setOf(
                    ErrorCuenta.NOMBRE_INVALIDO,
                    ErrorCuenta.TELEFONO_INVALIDO,
                    ErrorCuenta.CORREO_CORPORATIVO,
                    ErrorCuenta.DIRECCION_INVALIDA,
                    ErrorCuenta.CONTRASENA_DEBIL,
                    ErrorCuenta.CONTRASENAS_DISTINTAS
                )
            )
        )

        nodo(R.string.error_nombre).assertIsDisplayed()
        nodo(R.string.error_telefono).assertIsDisplayed()
        nodo(R.string.error_correo_corporativo).assertIsDisplayed()
        nodo(R.string.error_direccion).assertIsDisplayed()
        nodo(R.string.error_contrasena_debil).assertIsDisplayed()
        nodo(R.string.error_contrasenas_distintas).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_correo)).assertDoesNotExist()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_correo_en_uso)).assertDoesNotExist()
    }

    @Test
    fun muestraCorreoEnUsoBajoElCorreo() {
        mostrarCrearCuenta(EstadoCrearCuenta(correo = "ana@example.com", errores = setOf(ErrorCuenta.CORREO_EN_USO)))

        nodo(R.string.error_correo_en_uso).assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_nombre)).assertDoesNotExist()
    }

    @Test
    fun salirDeUnCampoAvisaOnPerderFocoConEseCampo() {
        mostrarCrearCuenta(EstadoCrearCuenta())

        nodo(R.string.campo_nombre).performClick()
        nodo(R.string.campo_telefono).performClick()
        Espresso.closeSoftKeyboard()

        assertEquals(listOf(CampoCuenta.NOMBRE), camposSinFoco)
    }
}
