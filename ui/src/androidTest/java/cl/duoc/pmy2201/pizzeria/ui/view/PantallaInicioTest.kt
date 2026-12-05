package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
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
}
