package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.CambioEstado
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda
import cl.duoc.pmy2201.pizzeria.util.formatearHora
import org.junit.Rule
import org.junit.Test

class PantallaMisPedidosTest {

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

    private val camila: Repartidor = Repartidor(
        id = 2,
        nombre = "Camila Fuentes",
        telefono = "+56922222222",
        disponible = true,
        distanciaKm = 1.2
    )

    /** Botones de acción que la vista del cliente no debe mostrar en ningún estado. */
    private val botonesDeAccion: List<Int> = listOf(
        R.string.boton_pasar_preparacion,
        R.string.boton_enviar_reparto,
        R.string.boton_esperando_repartidor,
        R.string.boton_en_reparto,
        R.string.boton_ya_salio,
        R.string.boton_cancelar_pedido,
        R.string.boton_eliminar,
        R.string.boton_compartir
    )

    private fun crearPedido(
        idPedido: Int,
        estado: EstadoPedido,
        repartidor: Repartidor? = null,
        items: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = 1))
    ): Pedido = Pedido(
        idPedido = idPedido,
        cliente = ana,
        items = items,
        notas = null,
        repartidor = repartidor,
        estado = estado
    )

    private fun mostrar(enCurso: List<Pedido>, anteriores: List<Pedido>) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaMisPedidos(enCurso = enCurso, anteriores = anteriores, onCerrarSesion = {})
            }
        }
    }

    private fun texto(id: Int): String = contexto.getString(id)

    private fun textoTotal(pedido: Pedido): String = contexto.getString(
        R.string.pedido_numero_total,
        pedido.idPedido,
        FormatoMoneda.formatear(pedido.calcularTotal().total)
    )

    @Test
    fun muestraLasSeccionesEnCursoYPedidosAnterioresConSusPedidos() {
        val recepcionado: Pedido = crearPedido(idPedido = 3, estado = EstadoPedido.RECEPCIONADO)
        val entregado: Pedido = crearPedido(idPedido = 1, estado = EstadoPedido.ENTREGADO, repartidor = camila)
        val cancelado: Pedido = crearPedido(idPedido = 2, estado = EstadoPedido.CANCELADO_EN_RECEPCION)

        mostrar(enCurso = listOf(recepcionado), anteriores = listOf(cancelado, entregado))

        reglaCompose.onNodeWithText(texto(R.string.filtro_en_curso)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.mis_pedidos_anteriores)).performScrollTo().assertIsDisplayed()
        listOf(recepcionado, entregado, cancelado).forEach { pedido: Pedido ->
            reglaCompose.onNodeWithText(textoTotal(pedido)).performScrollTo().assertIsDisplayed()
            reglaCompose.onNodeWithText(texto(recursoEstado(pedido.estado))).performScrollTo().assertIsDisplayed()
        }
        reglaCompose.onNodeWithText(texto(R.string.mis_pedidos_vacio)).assertDoesNotExist()
    }

    @Test
    fun modoSoloLecturaNoMuestraBotonesDeAccion() {
        val items: List<ItemPedido> = listOf(
            ItemPedido(producto = pepperoni, cantidad = 2, tamano = TamanoPizza.FAMILIAR)
        )
        val enCurso: List<Pedido> = listOf(
            crearPedido(idPedido = 4, estado = EstadoPedido.EN_CAMINO, repartidor = matias, items = items),
            crearPedido(idPedido = 3, estado = EstadoPedido.EN_PREPARACION),
            crearPedido(idPedido = 2, estado = EstadoPedido.RECEPCIONADO)
        )
        val anteriores: List<Pedido> = listOf(crearPedido(idPedido = 1, estado = EstadoPedido.ENTREGADO, repartidor = camila))

        mostrar(enCurso = enCurso, anteriores = anteriores)

        botonesDeAccion.forEach { id: Int -> reglaCompose.onNodeWithText(texto(id)).assertDoesNotExist() }
        val enCamino: Pedido = enCurso.first()
        reglaCompose.onNodeWithText(texto(R.string.estado_en_camino)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText("2 x ${pepperoni.nombre} (${texto(R.string.tamano_familiar)})")
            .performScrollTo()
            .assertIsDisplayed()
        reglaCompose.onNodeWithText(textoTotal(enCamino)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(contexto.getString(R.string.pedido_repartidor, matias.id, matias.nombre))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun verHistorialSigueDisponibleEnModoSoloLectura() {
        val historial: List<CambioEstado> = listOf(
            CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = 1_000L),
            CambioEstado(estado = EstadoPedido.EN_PREPARACION, momento = 120_000L)
        )
        val pedido: Pedido = crearPedido(idPedido = 1, estado = EstadoPedido.EN_PREPARACION).copiar(historial = historial)
        mostrar(enCurso = listOf(pedido), anteriores = emptyList())
        val lineas: List<String> = historial.map { cambio: CambioEstado ->
            "${texto(recursoEstado(cambio.estado))} · ${formatearHora(cambio.momento)}"
        }

        reglaCompose.onNodeWithText(texto(R.string.boton_ver_historial)).performScrollTo().performClick()

        lineas.forEach { linea: String -> reglaCompose.onNodeWithText(linea).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun sinPedidosMuestraAunNoTienesPedidosYNingunaSeccion() {
        mostrar(enCurso = emptyList(), anteriores = emptyList())

        reglaCompose.onNodeWithText(texto(R.string.mis_pedidos_vacio)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.filtro_en_curso)).assertDoesNotExist()
        reglaCompose.onNodeWithText(texto(R.string.mis_pedidos_anteriores)).assertDoesNotExist()
        reglaCompose.onNodeWithText(texto(R.string.titulo_mis_pedidos)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.promocion_descuento)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.opcion_cerrar_sesion)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun conPedidosNoMuestraElAvisoDeVacio() {
        mostrar(enCurso = emptyList(), anteriores = listOf(crearPedido(idPedido = 1, estado = EstadoPedido.ENTREGADO)))

        reglaCompose.onNodeWithText(texto(R.string.mis_pedidos_anteriores)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.filtro_en_curso)).assertDoesNotExist()
        reglaCompose.onNodeWithText(texto(R.string.mis_pedidos_vacio)).assertDoesNotExist()
    }

    @Test
    fun alLlegarUnPedidoApareceSuSeccionYSeOcultaElAviso() {
        val enCurso: MutableState<List<Pedido>> = mutableStateOf(emptyList())
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaMisPedidos(enCurso = enCurso.value, anteriores = emptyList(), onCerrarSesion = {})
            }
        }
        reglaCompose.onNodeWithText(texto(R.string.mis_pedidos_vacio)).performScrollTo().assertIsDisplayed()

        enCurso.value = listOf(crearPedido(idPedido = 1, estado = EstadoPedido.RECEPCIONADO))
        reglaCompose.waitForIdle()

        reglaCompose.onNodeWithText(texto(R.string.filtro_en_curso)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.mis_pedidos_vacio)).assertDoesNotExist()
    }
}
