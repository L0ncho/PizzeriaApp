package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EtapaCarga
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import org.junit.Rule
import org.junit.Test

class PantallaPrincipalTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun conCargandoDatosSeVeElMensajeYAlQuedarListaSeVeElContenido() {
        var etapa: EtapaCarga by mutableStateOf(EtapaCarga.CARGANDO_DATOS)
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaPrincipal(
                    pantallaActual = Pantalla.INICIO,
                    onNavegar = { _: Pantalla -> },
                    etapaCarga = etapa
                ) { _: Pantalla ->
                    PantallaInicio(
                        resumen = ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null),
                        erroresCarga = emptyList(),
                        onNavegar = { _: Pantalla -> },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        val cargandoDatos: String = contexto.getString(R.string.cargando_datos)
        val tituloResumen: String = contexto.getString(R.string.titulo_resumen)

        reglaCompose.onNodeWithText(cargandoDatos).assertIsDisplayed()
        reglaCompose.onNodeWithText(tituloResumen).assertDoesNotExist()

        etapa = EtapaCarga.LISTA
        // El reloj de la prueba avanza solo hasta que terminan el Fade Out del indicador y el Fade In del contenido.
        reglaCompose.waitForIdle()

        reglaCompose.onNodeWithText(tituloResumen).assertIsDisplayed()
        reglaCompose.onNodeWithText(cargandoDatos).assertDoesNotExist()
    }
}
