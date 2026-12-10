package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PantallaPedidosTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val ana: Cliente = Cliente(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123"
    )

    private val matias: Repartidor = Repartidor(
        id = 1,
        nombre = "Matías Rojas",
        telefono = "+56911111111",
        disponible = false,
        distanciaKm = 3.5
    )

    /** Ids recibidos por `onAvanzar` y `onCancelar` en cada prueba. */
    private val avanzados: MutableList<Int> = mutableListOf()
    private val cancelados: MutableList<Int> = mutableListOf()

    /** Textos recibidos por `onCompartir` en cada prueba. */
    private val compartidos: MutableList<String> = mutableListOf()

    private fun crearPedido(estado: EstadoPedido, repartidor: Repartidor? = null, idPedido: Int = 7): Pedido = Pedido(
        idPedido = idPedido,
        cliente = ana,
        items = listOf(ItemPedido(producto = pepperoni, cantidad = 2)),
        notas = null,
        repartidor = repartidor,
        estado = estado
    )

    private fun mostrar(pedido: Pedido, hayRepartidorDisponible: Boolean = true) {
        mostrarPedidos(pedidos = listOf(pedido), hayRepartidorDisponible = hayRepartidorDisponible)
    }

    private fun mostrarPedidos(
        pedidos: List<Pedido>,
        hayRepartidorDisponible: Boolean = true,
        idDestacado: Int? = null
    ) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaPedidos(
                    pedidos = pedidos,
                    hayRepartidorDisponible = hayRepartidorDisponible,
                    idDestacado = idDestacado,
                    onAvanzar = { idPedido: Int -> avanzados.add(idPedido) },
                    onCancelar = { idPedido: Int -> cancelados.add(idPedido) },
                    onCompartir = { texto: String -> compartidos.add(texto) }
                )
            }
        }
    }

    private fun texto(id: Int): String = contexto.getString(id)

    @Test
    fun recepcionadoMuestraSusDatosYPasarAPreparacionYCancelar() {
        mostrar(crearPedido(EstadoPedido.RECEPCIONADO))

        reglaCompose.onNodeWithText(ana.nombre).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.estado_recepcionado)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(textoPizzas(listOf(ItemPedido(producto = pepperoni, cantidad = 2))))
            .performScrollTo()
            .assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.pedido_entrega, ana.direccion))
            .performScrollTo()
            .assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.boton_cancelar_pedido)).performScrollTo().assertIsEnabled()
        reglaCompose.onNodeWithText(texto(R.string.boton_pasar_preparacion))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        assertEquals(listOf(7), avanzados)
    }

    @Test
    fun enPreparacionConRepartidorMuestraEnviarARepartoYCancelar() {
        mostrar(crearPedido(EstadoPedido.EN_PREPARACION), hayRepartidorDisponible = true)

        reglaCompose.onNodeWithText(texto(R.string.estado_en_preparacion)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.boton_enviar_reparto)).performScrollTo().assertIsEnabled()
        reglaCompose.onNodeWithText(texto(R.string.boton_cancelar_pedido)).performScrollTo().assertIsEnabled()
    }

    @Test
    fun enPreparacionSinRepartidorMuestraEsperandoRepartidorDeshabilitado() {
        mostrar(crearPedido(EstadoPedido.EN_PREPARACION), hayRepartidorDisponible = false)

        reglaCompose.onNodeWithText(texto(R.string.boton_esperando_repartidor)).performScrollTo().assertIsNotEnabled()
        reglaCompose.onNodeWithText(texto(R.string.boton_enviar_reparto)).assertDoesNotExist()
        reglaCompose.onNodeWithText(texto(R.string.boton_cancelar_pedido)).performScrollTo().assertIsEnabled()
    }

    @Test
    fun enCaminoMuestraSuRepartidorYLosBotonesDeshabilitados() {
        mostrar(crearPedido(EstadoPedido.EN_CAMINO, repartidor = matias))

        reglaCompose.onNodeWithText(texto(R.string.estado_en_camino)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.pedido_repartidor, matias.id, matias.nombre))
            .performScrollTo()
            .assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.boton_en_reparto)).performScrollTo().assertIsNotEnabled()
        reglaCompose.onNodeWithText(texto(R.string.boton_ya_salio)).performScrollTo().assertIsNotEnabled()
        reglaCompose.onNodeWithText(texto(R.string.boton_cancelar_pedido)).assertDoesNotExist()
    }

    @Test
    fun entregadoNoMuestraBotones() {
        mostrar(crearPedido(EstadoPedido.ENTREGADO, repartidor = matias))

        reglaCompose.onNodeWithText(texto(R.string.estado_entregado)).performScrollTo().assertIsDisplayed()
        listOf(
            R.string.boton_pasar_preparacion,
            R.string.boton_enviar_reparto,
            R.string.boton_esperando_repartidor,
            R.string.boton_en_reparto,
            R.string.boton_cancelar_pedido,
            R.string.boton_ya_salio
        ).forEach { id: Int ->
            reglaCompose.onNodeWithText(texto(id)).assertDoesNotExist()
        }
    }

    @Test
    fun canceladoEnPreparacionMuestraSuEstadoSinBotones() {
        mostrar(crearPedido(EstadoPedido.CANCELADO_EN_PREPARACION))

        reglaCompose.onNodeWithText(texto(R.string.estado_cancelado_en_preparacion)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.boton_cancelar_pedido)).assertDoesNotExist()
        reglaCompose.onNodeWithText(texto(R.string.boton_enviar_reparto)).assertDoesNotExist()
    }

    @Test
    fun confirmarCancelacionLlamaAOnCancelarConElId() {
        mostrar(crearPedido(EstadoPedido.RECEPCIONADO))

        reglaCompose.onNodeWithText(texto(R.string.boton_cancelar_pedido)).performScrollTo().performClick()
        reglaCompose.onNodeWithText(contexto.getString(R.string.dialogo_cancelar_titulo, 7)).assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.dialogo_cancelar_devuelve)).assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.dialogo_si_cancelar)).performClick()

        assertEquals(listOf(7), cancelados)
        reglaCompose.onNodeWithText(contexto.getString(R.string.dialogo_cancelar_titulo, 7)).assertDoesNotExist()
    }

    @Test
    fun responderNoAlDialogoNoLlamaAOnCancelar() {
        mostrar(crearPedido(EstadoPedido.EN_PREPARACION))

        reglaCompose.onNodeWithText(texto(R.string.boton_cancelar_pedido)).performScrollTo().performClick()
        reglaCompose.onNodeWithText(texto(R.string.dialogo_cancelar_no_devuelve)).assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.dialogo_no)).performClick()

        assertEquals(emptyList<Int>(), cancelados)
        reglaCompose.onNodeWithText(contexto.getString(R.string.dialogo_cancelar_titulo, 7)).assertDoesNotExist()
    }

    @Test
    fun tocarCompartirLlamaAOnCompartirConElTextoDelPedido() {
        val pedido: Pedido = crearPedido(EstadoPedido.EN_CAMINO, repartidor = matias)
        mostrar(pedido)

        reglaCompose.onNodeWithText(texto(R.string.boton_compartir)).performScrollTo().performClick()

        assertEquals(listOf(textoCompartirPedido(pedido, contexto)), compartidos)
    }

    /** Tarjeta del pedido [pedido], reconocida por su texto de número y total. */
    private fun tarjetaDe(pedido: Pedido): SemanticsMatcher = hasAnyChild(
        hasText(
            contexto.getString(
                R.string.pedido_numero_total,
                pedido.idPedido,
                FormatoMoneda.formatear(pedido.calcularTotal().total)
            )
        )
    )

    @Test
    fun conIdDestacadoEnUnaListaLargaSuTarjetaQuedaVisibleYSeleccionada() {
        val pedidos: List<Pedido> = (1..20).map { id: Int -> crearPedido(EstadoPedido.RECEPCIONADO, idPedido = id) }
        mostrarPedidos(pedidos = pedidos, idDestacado = 18)

        reglaCompose.onNode(tarjetaDe(pedidos[17])).assertIsDisplayed().assertIsSelected()
        reglaCompose.onNode(tarjetaDe(pedidos[18])).assertIsNotSelected()
        reglaCompose.onAllNodes(isSelected()).assertCountEquals(1)
    }
}
