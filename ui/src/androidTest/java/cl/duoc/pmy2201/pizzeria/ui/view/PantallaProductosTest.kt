package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import org.junit.Rule
import org.junit.Test

class PantallaProductosTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val napolitana: PizzaClasica = PizzaClasica(
        nombre = "Napolitana",
        precio = 10990.0,
        ingredientes = mapOf("Masa" to 1, "Tomate" to 150)
    )

    @Test
    fun productoDisponibleYNoDisponibleMuestranSuTexto() {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaProductos(
                    productos = listOf(pepperoni, napolitana),
                    disponibilidad = mapOf<Producto, Boolean>(pepperoni to true, napolitana to false)
                )
            }
        }

        // El nombre y la disponibilidad de cada producto son textos hermanos dentro de su tarjeta.
        reglaCompose
            .onNode(hasText(contexto.getString(R.string.disponible)) and hasAnySibling(hasText(pepperoni.nombre)))
            .assertIsDisplayed()
        reglaCompose
            .onNode(hasText(contexto.getString(R.string.no_disponible)) and hasAnySibling(hasText(napolitana.nombre)))
            .assertIsDisplayed()
    }
}
