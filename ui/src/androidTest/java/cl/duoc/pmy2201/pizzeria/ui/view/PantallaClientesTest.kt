package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.service.CampoCliente
import cl.duoc.pmy2201.pizzeria.service.FiltroClientes
import cl.duoc.pmy2201.pizzeria.service.OrdenClientes
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ClienteEnVista
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoClientes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Prueba solo la vista de Clientes: recibe un [EstadoClientes] fijo y registra los eventos que avisa.
 * La lista, los errores y los avisos son de `ClientesViewModel` y se prueban en `ClientesViewModelTest`.
 */
class PantallaClientesTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val ana: Cliente = Cliente(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123",
        preferencias = "Sin cebolla"
    )

    private val pedro: Cliente = Cliente(
        nombre = "Pedro Soto",
        telefono = "+56987654321",
        correo = null,
        direccion = "Calle Falsa 456"
    )

    private val busquedas: MutableList<String> = mutableListOf()
    private val pedidosDeEliminar: MutableList<Cliente> = mutableListOf()
    private var vecesNuevoCliente: Int = 0
    private var vecesConfirmarEliminar: Int = 0
    private var vecesCancelarFormulario: Int = 0

    private fun mostrar(estado: EstadoClientes) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaClientes(
                    estado = estado,
                    onCambiarBusqueda = { valor: String -> busquedas.add(valor) },
                    onCambiarFiltro = { _: FiltroClientes -> },
                    onCambiarOrden = { _: OrdenClientes -> },
                    onNuevoCliente = { vecesNuevoCliente++ },
                    onEditar = { _: Cliente -> },
                    onPedirEliminar = { cliente: Cliente -> pedidosDeEliminar.add(cliente) },
                    onCambiarCampo = { _: CampoCliente, _: String -> },
                    onCambiarPreferencias = { _: String -> },
                    onPerderFoco = { _: CampoCliente -> },
                    onGuardar = {},
                    onCancelarFormulario = { vecesCancelarFormulario++ },
                    onConfirmarEliminar = { vecesConfirmarEliminar++ },
                    onCancelarEliminar = {}
                )
            }
        }
    }

    private fun texto(@StringRes id: Int): String = contexto.getString(id)

    /** Estado con el formulario abierto para editar a Ana, con sus datos cargados. */
    private fun editandoAna(): EstadoClientes = EstadoClientes(
        formularioAbierto = true,
        editando = ana,
        nombre = ana.nombre,
        telefono = ana.telefono,
        correo = ana.correo.orEmpty(),
        direccion = ana.direccion,
        preferencias = ana.preferencias
    )

    @Test
    fun muestraLaListaConLaEtiquetaFrecuente() {
        mostrar(
            EstadoClientes(
                clientes = listOf(
                    ClienteEnVista(cliente = ana, frecuente = true),
                    ClienteEnVista(cliente = pedro, frecuente = false)
                )
            )
        )

        reglaCompose.onNodeWithText(ana.nombre).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.cliente_telefono, ana.telefonoParaMostrar()))
            .performScrollTo()
            .assertIsDisplayed()
        reglaCompose.onNodeWithText(ana.correo.orEmpty()).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(ana.preferencias).performScrollTo().assertIsDisplayed()
        reglaCompose.onAllNodesWithText(texto(R.string.etiqueta_frecuente)).assertCountEquals(1)
        reglaCompose.onNodeWithText(texto(R.string.sin_resultados)).assertDoesNotExist()

        // En pantallas bajas la tarjeta de Pedro aún no está compuesta en la lista perezosa y performScrollTo no la
        // encuentra: se desplaza la lista hasta ella.
        reglaCompose.onNode(hasScrollAction()).performScrollToNode(hasText(pedro.nombre))
        reglaCompose.onNodeWithText(pedro.nombre).assertIsDisplayed()
        reglaCompose
            .onNode(hasText(texto(R.string.etiqueta_frecuente)) and hasAnySibling(hasText(pedro.nombre)))
            .assertDoesNotExist()
    }

    @Test
    fun escribirEnLaBusquedaAvisaOnCambiarBusqueda() {
        mostrar(EstadoClientes())

        reglaCompose.onNodeWithText(texto(R.string.clientes_buscar)).performTextInput("Ana")
        Espresso.closeSoftKeyboard()

        // Con el estado fijo el campo sigue vacío y el teclado puede reenviar el texto: solo importa el primer aviso.
        assertTrue(busquedas.isNotEmpty())
        assertEquals("Ana", busquedas.first())
    }

    @Test
    fun nuevoClienteAvisaOnNuevoCliente() {
        mostrar(EstadoClientes())

        // El texto está fundido en el botón flotante: se busca sin fusionar y el toque sobre el texto lo recibe el botón.
        reglaCompose.onNodeWithText(texto(R.string.nuevo_cliente), useUnmergedTree = true).performClick()

        assertEquals(1, vecesNuevoCliente)
    }

    @Test
    fun conFormularioAbiertoMuestraElFormularioYSusErrores() {
        mostrar(
            EstadoClientes(
                formularioAbierto = true,
                camposConError = setOf(CampoCliente.NOMBRE, CampoCliente.TELEFONO)
            )
        )

        reglaCompose.onNodeWithText(texto(R.string.nuevo_cliente)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.error_nombre)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.error_telefono)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.error_correo)).assertDoesNotExist()
        reglaCompose.onNodeWithText(texto(R.string.error_direccion)).assertDoesNotExist()
        reglaCompose.onNodeWithText(texto(R.string.clientes_buscar)).assertDoesNotExist()
    }

    @Test
    fun alEditarElCorreoEstaDeshabilitado() {
        mostrar(editandoAna())

        reglaCompose.onNodeWithText(texto(R.string.titulo_editar_cliente)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.campo_correo)).performScrollTo().assertIsNotEnabled()
        reglaCompose.onNodeWithText(texto(R.string.campo_nombre)).performScrollTo().assertIsEnabled()
    }

    @Test
    fun alEditarUnClienteSinCorreoElCorreoEstaHabilitado() {
        mostrar(
            EstadoClientes(
                formularioAbierto = true,
                editando = pedro,
                nombre = pedro.nombre,
                telefono = pedro.telefono,
                direccion = pedro.direccion
            )
        )

        reglaCompose.onNodeWithText(texto(R.string.titulo_editar_cliente)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.campo_correo)).performScrollTo().assertIsEnabled()
    }

    @Test
    fun alCrearUnClienteElCorreoEstaHabilitado() {
        mostrar(EstadoClientes(formularioAbierto = true))

        reglaCompose.onNodeWithText(texto(R.string.nuevo_cliente)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.campo_correo)).performScrollTo().assertIsEnabled()
    }

    @Test
    fun eliminarAvisaOnPedirEliminarConElCliente() {
        mostrar(EstadoClientes(clientes = listOf(ClienteEnVista(cliente = ana, frecuente = false))))

        // performScrollTo desplaza lo mínimo y en pantallas bajas deja Eliminar bajo el botón flotante. Como haría el
        // usuario, se lleva la lista hasta su última tarjeta (índice 3, tras la búsqueda, los filtros y el orden):
        // el padding inferior la deja sobre el botón flotante.
        reglaCompose.onNode(hasScrollAction()).performScrollToIndex(3)
        reglaCompose.onNodeWithText(texto(R.string.boton_eliminar)).performClick()

        assertEquals(listOf(ana), pedidosDeEliminar)
    }

    @Test
    fun conClienteAEliminarMuestraElDialogoYSiEliminarAvisaOnConfirmarEliminar() {
        mostrar(
            EstadoClientes(
                clientes = listOf(ClienteEnVista(cliente = ana, frecuente = false)),
                clienteAEliminar = ana
            )
        )

        reglaCompose.onNodeWithText(contexto.getString(R.string.dialogo_eliminar_titulo, ana.nombre)).assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.dialogo_si_eliminar)).performClick()

        assertEquals(1, vecesConfirmarEliminar)
    }

    @Test
    fun atrasConElFormularioAbiertoAvisaOnCancelarFormulario() {
        mostrar(EstadoClientes(formularioAbierto = true))
        reglaCompose.waitForIdle()

        Espresso.pressBack()

        assertEquals(1, vecesCancelarFormulario)
    }
}
