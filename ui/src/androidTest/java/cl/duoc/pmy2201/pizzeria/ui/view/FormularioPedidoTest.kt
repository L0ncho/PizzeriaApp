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
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.util.esCorreoValido
import cl.duoc.pmy2201.pizzeria.util.esDireccionValida
import cl.duoc.pmy2201.pizzeria.util.esNombreValido
import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono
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

    /**
     * Imita `RegistroPedidoService.validarCliente` con las mismas funciones de `:util`, para probar la vista
     * con valores reales sin armar el servicio. El correo vacío se considera "sin correo" y es válido.
     */
    private fun validarComoElServicio(nombre: String, telefono: String, correo: String, direccion: String): Set<CampoPedido> =
        buildSet {
            if (!esNombreValido(nombre)) add(CampoPedido.NOMBRE)
            if (normalizarTelefono(telefono) == null) add(CampoPedido.TELEFONO)
            if (correo.isNotBlank() && !esCorreoValido(correo)) add(CampoPedido.CORREO)
            if (!esDireccionValida(direccion)) add(CampoPedido.DIRECCION)
        }

    private fun mostrarFormulario() {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaNuevoPedido(
                    productos = listOf(pepperoni),
                    disponibilidad = mapOf<Producto, Boolean>(pepperoni to true),
                    ultimoResultado = null,
                    onValidarCliente = this::validarComoElServicio,
                    onRegistrar = { _: SolicitudPedido -> }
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
    fun nombreInvalidoSinSalirDelCampoNoMuestraError() {
        mostrarFormulario()

        campo(R.string.campo_nombre).performTextInput("A")
        cerrarTeclado()

        reglaCompose.onNodeWithText(contexto.getString(R.string.error_nombre)).assertDoesNotExist()
    }

    @Test
    fun nombreInvalidoMuestraErrorAlPasarAOtroCampo() {
        mostrarFormulario()
        campo(R.string.campo_nombre).performTextInput("A")

        campo(R.string.campo_telefono).performClick()
        cerrarTeclado()

        reglaCompose.onNodeWithText(contexto.getString(R.string.error_nombre)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun corregirElNombreQuitaElErrorSinTocarContinuar() {
        mostrarFormulario()
        campo(R.string.campo_nombre).performTextInput("A")
        campo(R.string.campo_telefono).performClick()
        cerrarTeclado()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_nombre)).performScrollTo().assertIsDisplayed()

        campo(R.string.campo_nombre).performTextInput("na")
        cerrarTeclado()

        reglaCompose.onNodeWithText(contexto.getString(R.string.error_nombre)).assertDoesNotExist()
        reglaCompose.onNodeWithText(contexto.getString(R.string.titulo_datos_cliente)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun correoVacioNuncaMuestraError() {
        mostrarFormulario()

        campo(R.string.campo_correo).performClick()
        campo(R.string.campo_direccion).performClick()
        cerrarTeclado()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_correo)).assertDoesNotExist()

        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_continuar)).performScrollTo().performClick()
        cerrarTeclado()

        reglaCompose.onNodeWithText(contexto.getString(R.string.error_nombre)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.error_correo)).assertDoesNotExist()
    }
}
