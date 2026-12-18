package cl.duoc.pmy2201.pizzeria

import android.content.Context
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.R
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Tiempo máximo de espera, en milisegundos, para cargas y cambios de pantalla. */
private const val ESPERA_MILLIS: Long = 10_000L

/**
 * Pruebas de punta a punta entre Activities, sin stubs: integran las Activities reales con el
 * [ContenedorDependencias] que comparte [PizzeriaApplication] y con los CSV de `assets/`.
 *
 * El contenedor vive mientras viva el proceso y se comparte con las demás pruebas, por eso se usan nombres
 * de cliente únicos ([nombreUnico]) y los totales se comparan contra los que había antes de la prueba.
 */
class FlujoEntreActivitiesTest {

    @get:Rule
    val reglaCompose: ComposeTestRule = createEmptyComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun prepararPermisos() {
        concederNotificaciones()
        iniciarSesionPersonal()
    }

    @After
    fun cerrarSesion() {
        cerrarSesionDePrueba()
    }

    /** Espera hasta que exista al menos un nodo que cumpla [condicion]. */
    private fun esperarNodo(condicion: SemanticsMatcher) {
        reglaCompose.waitUntil(timeoutMillis = ESPERA_MILLIS) {
            reglaCompose.onAllNodes(condicion).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * Registra un pedido en Nuevo pedido y comprueba que se ve en Pedidos y en el resumen de Inicio.
     *
     * Antes de escribir o tocar cada elemento del formulario se desplaza hasta él, y el teclado se cierra antes
     * de "Continuar": en pantallas chicas, con el teclado abierto el área visible de la lista se achica y el botón
     * queda fuera de la vista; `performClick` no desplaza la lista, así que el toque no llegaría al botón y el
     * formulario no avanzaría al paso 2.
     */
    @Test
    fun pedidoRegistradoEnNuevoPedidoSeVeEnPedidosYEnElResumenDeInicio() {
        val contenedor: ContenedorDependencias =
            ApplicationProvider.getApplicationContext<PizzeriaApplication>().contenedor
        val resumenAnterior: ResumenDia = contenedor.registroPedidoService.resumen()
        val nombre: String = nombreUnico()

        ActivityScenario.launch(NuevoPedidoActivity::class.java).use {
            reglaCompose.onNodeWithText(contexto.getString(R.string.campo_nombre))
                .performScrollTo()
                .performTextInput(nombre)
            reglaCompose.onNodeWithText(contexto.getString(R.string.campo_telefono))
                .performScrollTo()
                .performTextInput("912345678")
            reglaCompose.onNodeWithText(contexto.getString(R.string.campo_direccion))
                .performScrollTo()
                .performTextInput("Avenida Siempre Viva 742")
            Espresso.closeSoftKeyboard()
            reglaCompose.onNodeWithText(contexto.getString(R.string.boton_continuar)).performScrollTo().performClick()

            // Pepperoni viene de pizzas.csv; se espera a que la carga indique que está disponible.
            val agregarPepperoni: SemanticsMatcher =
                hasContentDescription(contexto.getString(R.string.agregar_pizza, "Pepperoni")) and isEnabled()
            esperarNodo(agregarPepperoni)
            reglaCompose.onNode(agregarPepperoni).performScrollTo().performClick()
            reglaCompose.onNodeWithText(contexto.getString(R.string.boton_registrar)).performScrollTo().performClick()

            // Al registrarse, el formulario vuelve al paso 1 y muestra el mensaje con el nombre del cliente.
            esperarNodo(hasText(contexto.getString(R.string.titulo_datos_cliente)))
            reglaCompose.onNodeWithText(nombre, substring = true).assertExists()
        }

        ActivityScenario.launch(PedidosActivity::class.java).use {
            // Otras pruebas del proceso también registran pedidos y este queda al final de la lista perezosa:
            // fuera de la vista su tarjeta no está compuesta, así que primero se desplaza la lista hasta ella.
            reglaCompose.onNode(hasScrollAction()).performScrollToNode(hasText(nombre, substring = true))
            reglaCompose.onNodeWithText(nombre, substring = true).assertIsDisplayed()
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            esperarNodo(hasText(contexto.getString(R.string.titulo_resumen)))
            // En pantallas chicas el resumen puede quedar bajo el logo y los textos de Inicio, fuera de la vista.
            reglaCompose.onNodeWithText(nombre).performScrollTo().assertIsDisplayed()
            reglaCompose.onNode(
                hasText((resumenAnterior.totalClientes + 1).toString()) and
                    hasAnySibling(hasText(contexto.getString(R.string.etiqueta_clientes)))
            ).performScrollTo().assertIsDisplayed()
            reglaCompose.onNode(
                hasText((resumenAnterior.totalPedidos + 1).toString()) and
                    hasAnySibling(hasText(contexto.getString(R.string.etiqueta_pedidos)))
            ).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun productosActivityAbiertaDirectamenteMuestraLosProductosDelCsv() {
        ActivityScenario.launch(ProductosActivity::class.java).use {
            esperarNodo(hasText("Pepperoni"))

            reglaCompose.onNodeWithText("Pepperoni").assertIsDisplayed()
            reglaCompose.onNodeWithText("Cuatro Quesos").assertIsDisplayed()
        }
    }
}
