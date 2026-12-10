package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PantallaInicioTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun resumenRecibidoSeMuestraYSeActualizaAlCambiar() {
        var resumen: ResumenDia by mutableStateOf(
            ResumenDia(totalClientes = 1, totalPedidos = 2, nombreUltimoCliente = null)
        )
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaInicio(resumen = resumen, erroresCarga = emptyList(), onNavegar = { _: Pantalla -> })
            }
        }
        val sinRegistros: String = contexto.getString(R.string.sin_registros)

        reglaCompose.onNodeWithText("1").assertIsDisplayed()
        reglaCompose.onNodeWithText("2").assertIsDisplayed()
        reglaCompose.onNodeWithText(sinRegistros).assertIsDisplayed()

        resumen = ResumenDia(totalClientes = 4, totalPedidos = 6, nombreUltimoCliente = "Ana Pérez")
        reglaCompose.waitForIdle()

        reglaCompose.onNodeWithText("4").assertIsDisplayed()
        reglaCompose.onNodeWithText("6").assertIsDisplayed()
        reglaCompose.onNodeWithText("Ana Pérez").assertIsDisplayed()
        reglaCompose.onNodeWithText("1").assertDoesNotExist()
        reglaCompose.onNodeWithText("2").assertDoesNotExist()
        reglaCompose.onNodeWithText(sinRegistros).assertDoesNotExist()
    }

    /** Muestra [PantallaInicio] con el resumen en 0, sin avisos y con [onNavegar]. */
    private fun mostrarInicio(onNavegar: (Pantalla) -> Unit = { _: Pantalla -> }) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaInicio(
                    resumen = ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null),
                    erroresCarga = emptyList(),
                    onNavegar = onNavegar
                )
            }
        }
    }

    @Test
    fun seVenElLogoElLemaYLaDescripcion() {
        mostrarInicio()

        // En pantallas pequeñas los elementos de más abajo pueden quedar fuera de la vista: se desplaza hasta cada uno.
        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.descripcion_logo))
            .performScrollTo()
            .assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.texto_lema)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.texto_descripcion_app))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun cadaAccesoDirectoEsUnBotonQueLlamaAOnNavegarConSuPantalla() {
        val pantallasElegidas: MutableList<Pantalla> = mutableListOf()
        mostrarInicio(onNavegar = { pantalla: Pantalla -> pantallasElegidas.add(pantalla) })
        val esBoton: SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

        accesosDirectos().forEach { opcion: OpcionMenu ->
            reglaCompose.onNode(hasText(contexto.getString(opcion.titulo)) and esBoton)
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
        }

        assertEquals(accesosDirectos().map { opcion: OpcionMenu -> opcion.pantalla }, pantallasElegidas)
    }
}
