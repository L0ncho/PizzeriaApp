package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import org.junit.Rule
import org.junit.Test

class FormularioPedidoTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    @Test
    fun datosInvalidosAlContinuarMuestranErroresYNoAvanzanAlPaso2() {
        // La validación es del servicio: aquí se simula su respuesta para los campos vacíos.
        val camposInvalidos: Set<CampoPedido> = setOf(CampoPedido.NOMBRE, CampoPedido.TELEFONO, CampoPedido.DIRECCION)
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaNuevoPedido(
                    productos = listOf(pepperoni),
                    disponibilidad = mapOf<Producto, Boolean>(pepperoni to true),
                    ultimoResultado = null,
                    onValidarCliente = { _: String, _: String, _: String, _: String -> camposInvalidos },
                    onRegistrar = { _: SolicitudPedido -> }
                )
            }
        }

        // En horizontal el botón queda bajo los campos, fuera de la vista: performClick no desplaza la lista.
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_continuar)).performScrollTo().performClick()

        // En pantallas pequeñas los campos de más abajo pueden quedar fuera de la vista: se desplaza hasta cada uno.
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_nombre)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_telefono)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_direccion)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.titulo_datos_cliente)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.titulo_elegir_pizza)).assertDoesNotExist()
    }
}
