package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoFormulario
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PasoFormulario
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Prueba solo la vista del formulario: recibe un [EstadoFormulario] fijo y registra los eventos que avisa.
 * Los errores, los pasos y la limpieza del formulario son de `RegistroViewModel` y se prueban en `RegistroViewModelTest`.
 */
class FormularioPedidoTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val datosCambiados: MutableList<Pair<CampoPedido, String>> = mutableListOf()
    private val camposSinFoco: MutableList<CampoPedido> = mutableListOf()
    private val cantidadesCambiadas: MutableList<Pair<Producto, Int>> = mutableListOf()
    private val tamanosCambiados: MutableList<TamanoPizza> = mutableListOf()
    private var vecesContinuar: Int = 0

    private fun mostrarFormulario(estado: EstadoFormulario) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaNuevoPedido(
                    estado = estado,
                    productos = listOf(pepperoni),
                    disponibilidad = mapOf<Producto, Boolean>(pepperoni to true),
                    ultimoResultado = null,
                    onCambiarDatoCliente = { campo: CampoPedido, valor: String -> datosCambiados.add(campo to valor) },
                    onPerderFoco = { campo: CampoPedido -> camposSinFoco.add(campo) },
                    onContinuar = { vecesContinuar++ },
                    onVolver = {},
                    onCambiarCantidad = { producto: Producto, cantidad: Int -> cantidadesCambiadas.add(producto to cantidad) },
                    onCambiarTamano = { tamano: TamanoPizza -> tamanosCambiados.add(tamano) },
                    onCambiarNotas = { _: String -> },
                    onRegistrar = {}
                )
            }
        }
    }

    /** Campo del paso 1 con la etiqueta [etiqueta], desplazándose hasta él. */
    private fun campo(@StringRes etiqueta: Int): SemanticsNodeInteraction =
        reglaCompose.onNodeWithText(contexto.getString(etiqueta)).performScrollTo()

    /**
     * Cierra el teclado antes de verificar nodos. En una pantalla chica en horizontal el teclado ocupa toda la
     * pantalla (modo de extracción) y tapa el formulario, así que los textos quedarían como no visibles.
     */
    private fun cerrarTeclado() {
        Espresso.closeSoftKeyboard()
    }

    @Test
    fun muestraLosErroresDeCamposConError() {
        mostrarFormulario(
            EstadoFormulario(camposConError = setOf(CampoPedido.NOMBRE, CampoPedido.TELEFONO, CampoPedido.DIRECCION))
        )

        // En pantallas pequeñas los campos de más abajo pueden quedar fuera de la vista: se desplaza hasta cada uno.
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_nombre)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_telefono)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_direccion)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_correo)).assertDoesNotExist()
        reglaCompose.onNodeWithText(contexto.getString(R.string.titulo_elegir_pizza)).assertDoesNotExist()
    }

    @Test
    fun escribirEnUnCampoAvisaOnCambiarDatoCliente() {
        mostrarFormulario(EstadoFormulario())

        campo(R.string.campo_nombre).performTextInput("Ana")
        cerrarTeclado()

        // Con el estado fijo el campo sigue vacío y el teclado puede reenviar el texto: solo importa el primer aviso.
        assertTrue(datosCambiados.isNotEmpty())
        assertEquals(CampoPedido.NOMBRE to "Ana", datosCambiados.first())
    }

    @Test
    fun salirDeUnCampoAvisaOnPerderFocoConEseCampo() {
        mostrarFormulario(EstadoFormulario())

        campo(R.string.campo_nombre).performClick()
        campo(R.string.campo_telefono).performClick()

        assertEquals(listOf(CampoPedido.NOMBRE), camposSinFoco)
    }

    @Test
    fun continuarAvisaOnContinuar() {
        mostrarFormulario(EstadoFormulario())

        // En horizontal el botón queda bajo los campos, fuera de la vista: performClick no desplaza la lista.
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_continuar)).performScrollTo().performClick()

        assertEquals(1, vecesContinuar)
    }

    @Test
    fun agregarEnElegirPizzasAvisaOnCambiarCantidad() {
        mostrarFormulario(
            EstadoFormulario(
                paso = PasoFormulario.ELEGIR_PIZZAS,
                nombre = "Ana",
                telefono = "912345678",
                cantidades = mapOf<Producto, Int>(pepperoni to 2),
                totalPizzas = 2
            )
        )

        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.agregar_pizza, pepperoni.nombre))
            .performScrollTo()
            .performClick()

        assertEquals(listOf<Pair<Producto, Int>>(pepperoni to 3), cantidadesCambiadas)
    }

    @Test
    fun chipFamiliarEnElegirPizzasAvisaOnCambiarTamano() {
        mostrarFormulario(
            EstadoFormulario(
                paso = PasoFormulario.ELEGIR_PIZZAS,
                nombre = "Ana",
                telefono = "912345678"
            )
        )

        val textoFamiliar: String =
            contexto.getString(R.string.tamano_familiar_recargo, FormatoMoneda.formatear(TamanoPizza.FAMILIAR.recargo))
        reglaCompose.onNodeWithText(textoFamiliar).performScrollTo().performClick()

        assertEquals(listOf(TamanoPizza.FAMILIAR), tamanosCambiados)
    }
}
