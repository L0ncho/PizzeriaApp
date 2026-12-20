package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RepartidorEnVista
import cl.duoc.pmy2201.pizzeria.util.formatearTelefono
import org.junit.Rule
import org.junit.Test

class PantallaRepartidoresTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val matias: Repartidor =
        Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = true, distanciaKm = 3.5)

    private val diego: Repartidor =
        Repartidor(id = 3, nombre = "Diego Soto", telefono = "+56933333333", disponible = false, distanciaKm = 2.0)

    private fun mostrar(repartidores: List<RepartidorEnVista>) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaRepartidores(repartidores = repartidores)
            }
        }
    }

    /**
     * Desplaza la lista hasta [texto] y comprueba que se ve. Se desplaza la lista y no el nodo porque, en pantallas
     * bajas, la tarjeta de un repartidor que no es el primero puede no estar compuesta todavía.
     */
    private fun verificarTexto(texto: String) {
        reglaCompose.onNode(hasScrollAction()).performScrollToNode(hasText(texto))
        reglaCompose.onNodeWithText(texto).assertIsDisplayed()
    }

    @Test
    fun repartidorDisponibleMuestraSusDatos() {
        mostrar(listOf(RepartidorEnVista(repartidor = matias, idPedidoEnReparto = null)))

        verificarTexto(contexto.getString(R.string.repartidor_codigo_nombre, matias.id, matias.nombre))
        verificarTexto(contexto.getString(R.string.repartidor_telefono, formatearTelefono(matias.telefono)))
        verificarTexto(contexto.getString(R.string.repartidor_distancia, "3,5"))
        verificarTexto(contexto.getString(R.string.disponible))
        reglaCompose.onNodeWithText(contexto.getString(R.string.repartidor_en_reparto)).assertDoesNotExist()
    }

    @Test
    fun repartidorEnRepartoMuestraSuEstadoYElPedidoQueLleva() {
        mostrar(
            listOf(
                RepartidorEnVista(repartidor = matias, idPedidoEnReparto = null),
                RepartidorEnVista(repartidor = diego, idPedidoEnReparto = 4)
            )
        )

        verificarTexto(contexto.getString(R.string.repartidor_codigo_nombre, diego.id, diego.nombre))
        verificarTexto(contexto.getString(R.string.repartidor_en_reparto))
        verificarTexto(contexto.getString(R.string.repartidor_lleva_pedido, 4))
        reglaCompose.onNodeWithText(contexto.getString(R.string.no_disponible)).assertDoesNotExist()
    }

    @Test
    fun repartidorNoDisponibleSinPedidoMuestraNoDisponible() {
        mostrar(listOf(RepartidorEnVista(repartidor = diego, idPedidoEnReparto = null)))

        verificarTexto(contexto.getString(R.string.no_disponible))
        reglaCompose.onNodeWithText(contexto.getString(R.string.repartidor_en_reparto)).assertDoesNotExist()
        reglaCompose.onNodeWithText(contexto.getString(R.string.disponible)).assertDoesNotExist()
    }

    @Test
    fun listaVaciaMuestraElAviso() {
        mostrar(emptyList())

        verificarTexto(contexto.getString(R.string.repartidores_vacio))
    }
}
