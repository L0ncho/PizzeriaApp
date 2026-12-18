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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EtapaCarga
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MarcoPantallaTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Muestra [MarcoPantalla] en [pantalla], con la carga terminada y contenido vacío. */
    private fun mostrarMarco(
        pantalla: Pantalla,
        onNavegar: (Pantalla) -> Unit = { _: Pantalla -> },
        onAtras: () -> Unit = {},
        onCerrarSesion: () -> Unit = {}
    ) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                MarcoPantalla(
                    pantalla = pantalla,
                    etapaCarga = EtapaCarga.LISTA,
                    onNavegar = onNavegar,
                    onAtras = onAtras,
                    onCerrarSesion = onCerrarSesion
                ) {}
            }
        }
    }

    @Test
    fun conCargandoDatosSeVeElMensajeYAlQuedarListaSeVeElContenido() {
        var etapa: EtapaCarga by mutableStateOf(EtapaCarga.CARGANDO_DATOS)
        reglaCompose.setContent {
            PizzeriaAppTheme {
                MarcoPantalla(
                    pantalla = Pantalla.INICIO,
                    etapaCarga = etapa,
                    onNavegar = { _: Pantalla -> },
                    onAtras = {},
                    onCerrarSesion = {}
                ) {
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

    @Test
    fun enInicioNoSeVeLaFlechaDeVolver() {
        mostrarMarco(pantalla = Pantalla.INICIO)

        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.descripcion_volver)).assertDoesNotExist()
    }

    @Test
    fun fueraDeInicioSeVeLaFlechaYAlTocarlaLlamaAOnAtras() {
        var vecesAtras: Int = 0
        mostrarMarco(pantalla = Pantalla.PEDIDOS, onAtras = { vecesAtras++ })
        val descripcionVolver: String = contexto.getString(R.string.descripcion_volver)

        reglaCompose.onNodeWithContentDescription(descripcionVolver).assertIsDisplayed()
        reglaCompose.onNodeWithContentDescription(descripcionVolver).performClick()

        assertEquals(1, vecesAtras)
    }

    @Test
    fun alElegirUnaOpcionDelMenuSeLlamaAOnNavegarConSuPantalla() {
        val pantallasElegidas: MutableList<Pantalla> = mutableListOf()
        // En Inicio el título es la bienvenida, así el texto de la opción no se repite en la barra superior.
        mostrarMarco(pantalla = Pantalla.INICIO, onNavegar = { pantalla: Pantalla -> pantallasElegidas.add(pantalla) })

        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.descripcion_menu)).performClick()
        reglaCompose.onNodeWithText(contexto.getString(R.string.seccion_clientes)).performClick()

        assertEquals(listOf(Pantalla.CLIENTES), pantallasElegidas)
    }

    @Test
    fun alElegirCerrarSesionEnElMenuSeLlamaAOnCerrarSesion() {
        var vecesCerrarSesion: Int = 0
        val pantallasElegidas: MutableList<Pantalla> = mutableListOf()
        mostrarMarco(
            pantalla = Pantalla.INICIO,
            onNavegar = { pantalla: Pantalla -> pantallasElegidas.add(pantalla) },
            onCerrarSesion = { vecesCerrarSesion++ }
        )

        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.descripcion_menu)).performClick()
        reglaCompose.onNodeWithText(contexto.getString(R.string.opcion_cerrar_sesion)).performClick()

        assertEquals(1, vecesCerrarSesion)
        assertEquals(emptyList<Pantalla>(), pantallasElegidas)
    }
}
