package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TipoPizza
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import org.junit.Assert.assertEquals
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

    /** Tipos recibidos por `onCambiarFiltro` en cada prueba. */
    private val filtrosElegidos: MutableList<TipoPizza?> = mutableListOf()

    private fun mostrar(
        productos: List<Producto> = listOf(pepperoni, napolitana),
        disponibilidad: Map<Producto, Boolean> = emptyMap(),
        filtro: TipoPizza? = null
    ) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaProductos(
                    productos = productos,
                    disponibilidad = disponibilidad,
                    filtro = filtro,
                    onCambiarFiltro = { tipo: TipoPizza? -> filtrosElegidos.add(tipo) }
                )
            }
        }
    }

    private fun texto(id: Int): String = contexto.getString(id)

    @Test
    fun productoDisponibleYNoDisponibleMuestranSuTexto() {
        mostrar(disponibilidad = mapOf<Producto, Boolean>(pepperoni to true, napolitana to false))

        // El nombre y la disponibilidad de cada producto son textos hermanos dentro de su tarjeta.
        reglaCompose
            .onNode(hasText(texto(R.string.disponible)) and hasAnySibling(hasText(pepperoni.nombre)))
            .assertIsDisplayed()
        reglaCompose
            .onNode(hasText(texto(R.string.no_disponible)) and hasAnySibling(hasText(napolitana.nombre)))
            .assertIsDisplayed()
    }

    @Test
    fun cadaProductoMuestraSusIngredientes() {
        mostrar()

        reglaCompose
            .onNode(
                hasText(contexto.getString(R.string.producto_ingredientes, "Masa, Pepperoni")) and
                    hasAnySibling(hasText(pepperoni.nombre))
            )
            .assertIsDisplayed()
        reglaCompose
            .onNode(
                hasText(contexto.getString(R.string.producto_ingredientes, "Masa, Tomate")) and
                    hasAnySibling(hasText(napolitana.nombre))
            )
            .assertIsDisplayed()
    }

    @Test
    fun tocarUnChipAvisaElTipoElegido() {
        mostrar()

        listOf(
            R.string.filtro_clasicas,
            R.string.filtro_especiales,
            R.string.filtro_de_la_casa,
            R.string.filtro_todas
        ).forEach { id: Int ->
            reglaCompose.onNodeWithText(texto(id)).performClick()
        }

        assertEquals(listOf(TipoPizza.CLASICA, TipoPizza.ESPECIAL, TipoPizza.DE_LA_CASA, null), filtrosElegidos)
    }

    @Test
    fun filtroSinProductosMuestraSinResultados() {
        mostrar(productos = emptyList(), filtro = TipoPizza.ESPECIAL)

        reglaCompose.onNodeWithText(texto(R.string.sin_resultados)).assertIsDisplayed()
    }

    @Test
    fun conProductosNoMuestraSinResultados() {
        mostrar(filtro = TipoPizza.CLASICA)

        reglaCompose.onNodeWithText(texto(R.string.sin_resultados)).assertDoesNotExist()
    }
}
