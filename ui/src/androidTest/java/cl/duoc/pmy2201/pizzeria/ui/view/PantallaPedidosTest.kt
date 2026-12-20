package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.CambioEstado
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.FiltroPedidos
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda
import cl.duoc.pmy2201.pizzeria.util.formatearHora
import java.time.LocalDate
import java.time.ZoneId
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

    /** Filtros, búsquedas e ids recibidos por `onCambiarFiltro`, `onCambiarBusqueda` y `onPedirEliminar`. */
    private val filtrosElegidos: MutableList<FiltroPedidos> = mutableListOf()
    private val busquedas: MutableList<String> = mutableListOf()
    private val porEliminar: MutableList<Int> = mutableListOf()

    /** Veces que se llamó a `onConfirmarEliminar` y a `onCancelarEliminar`. */
    private var confirmacionesEliminar: Int = 0
    private var cancelacionesEliminar: Int = 0

    private fun crearPedido(
        estado: EstadoPedido,
        repartidor: Repartidor? = null,
        idPedido: Int = 7,
        items: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = 2)),
        notas: String? = null
    ): Pedido = Pedido(
        idPedido = idPedido,
        cliente = ana,
        items = items,
        notas = notas,
        repartidor = repartidor,
        estado = estado
    )

    private fun mostrar(pedido: Pedido, hayRepartidorDisponible: Boolean = true) {
        mostrarPedidos(pedidos = listOf(pedido), hayRepartidorDisponible = hayRepartidorDisponible)
    }

    private fun mostrarPedidos(
        pedidos: List<Pedido>,
        hayRepartidorDisponible: Boolean = true,
        idDestacado: Int? = null,
        pedidoAEliminar: Int? = null
    ) {
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaDePrueba(
                    pedidos = pedidos,
                    hayRepartidorDisponible = hayRepartidorDisponible,
                    idDestacado = idDestacado,
                    pedidoAEliminar = pedidoAEliminar
                )
            }
        }
    }

    /** [PantallaPedidos] con filtro TODOS y búsqueda vacía, que registra en las listas de la prueba cada evento. */
    @Composable
    private fun PantallaDePrueba(
        pedidos: List<Pedido>,
        hayRepartidorDisponible: Boolean = true,
        idDestacado: Int? = null,
        pedidoAEliminar: Int? = null
    ) {
        PantallaPedidos(
            pedidos = pedidos,
            hayRepartidorDisponible = hayRepartidorDisponible,
            idDestacado = idDestacado,
            filtro = FiltroPedidos.TODOS,
            busqueda = "",
            pedidoAEliminar = pedidoAEliminar,
            onAvanzar = { idPedido: Int -> avanzados.add(idPedido) },
            onCancelar = { idPedido: Int -> cancelados.add(idPedido) },
            onCompartir = { texto: String -> compartidos.add(texto) },
            onCambiarFiltro = { filtro: FiltroPedidos -> filtrosElegidos.add(filtro) },
            onCambiarBusqueda = { texto: String -> busquedas.add(texto) },
            onPedirEliminar = { idPedido: Int -> porEliminar.add(idPedido) },
            onConfirmarEliminar = { confirmacionesEliminar++ },
            onCancelarEliminar = { cancelacionesEliminar++ }
        )
    }

    private fun texto(id: Int): String = contexto.getString(id)

    private fun textoPizzasDe(items: List<ItemPedido>): String =
        textoPizzas(items) { tamano: TamanoPizza -> nombreTamano(tamano, contexto) }

    @Test
    fun recepcionadoMuestraSusDatosYPasarAPreparacionYCancelar() {
        mostrar(crearPedido(EstadoPedido.RECEPCIONADO))

        reglaCompose.onNodeWithText(ana.nombre).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.estado_recepcionado)).performScrollTo().assertIsDisplayed()
        reglaCompose.onNodeWithText(textoPizzasDe(listOf(ItemPedido(producto = pepperoni, cantidad = 2))))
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

    @Test
    fun chipsDeFiltroAvisanElFiltroElegido() {
        mostrar(crearPedido(EstadoPedido.RECEPCIONADO))

        listOf(
            R.string.filtro_en_curso,
            R.string.filtro_entregados,
            R.string.filtro_cancelados,
            R.string.filtro_todos
        ).forEach { id: Int ->
            reglaCompose.onNodeWithText(texto(id)).performScrollTo().performClick()
        }

        assertEquals(
            listOf(FiltroPedidos.EN_CURSO, FiltroPedidos.ENTREGADOS, FiltroPedidos.CANCELADOS, FiltroPedidos.TODOS),
            filtrosElegidos
        )
    }

    @Test
    fun escribirEnLaBusquedaAvisaElTexto() {
        mostrar(crearPedido(EstadoPedido.RECEPCIONADO))

        reglaCompose.onNodeWithText(texto(R.string.pedidos_buscar)).performTextInput("Ana")

        assertEquals("Ana", busquedas.last())
    }

    @Test
    fun eliminarSoloApareceEnPedidosEntregadosOCancelados() {
        val conEliminar: Set<EstadoPedido> = setOf(
            EstadoPedido.ENTREGADO,
            EstadoPedido.CANCELADO_EN_RECEPCION,
            EstadoPedido.CANCELADO_EN_PREPARACION
        )
        var estadoMostrado: EstadoPedido by mutableStateOf(EstadoPedido.RECEPCIONADO)
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaDePrueba(pedidos = listOf(crearPedido(estadoMostrado)))
            }
        }

        EstadoPedido.entries.forEach { estado: EstadoPedido ->
            estadoMostrado = estado
            reglaCompose.waitForIdle()
            if (estado in conEliminar) {
                reglaCompose.onNodeWithText(texto(R.string.boton_eliminar)).performScrollTo().assertIsDisplayed()
            } else {
                reglaCompose.onNodeWithText(texto(R.string.boton_eliminar)).assertDoesNotExist()
            }
        }
    }

    @Test
    fun tocarEliminarAvisaElIdDelPedido() {
        mostrar(crearPedido(EstadoPedido.ENTREGADO, repartidor = matias))

        reglaCompose.onNodeWithText(texto(R.string.boton_eliminar)).performScrollTo().performClick()

        assertEquals(listOf(7), porEliminar)
    }

    @Test
    fun dialogoDeEliminarMuestraSusTextosYSiEliminarAvisa() {
        mostrarPedidos(pedidos = listOf(crearPedido(EstadoPedido.ENTREGADO, repartidor = matias)), pedidoAEliminar = 7)

        reglaCompose.onNodeWithText(contexto.getString(R.string.dialogo_eliminar_pedido_titulo, 7)).assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.dialogo_eliminar_pedido_texto)).assertIsDisplayed()
        reglaCompose.onNodeWithText(texto(R.string.dialogo_si_eliminar)).performClick()

        assertEquals(1, confirmacionesEliminar)
        assertEquals(0, cancelacionesEliminar)
    }

    @Test
    fun responderNoAlDialogoDeEliminarAvisaCancelar() {
        mostrarPedidos(pedidos = listOf(crearPedido(EstadoPedido.CANCELADO_EN_RECEPCION)), pedidoAEliminar = 7)

        reglaCompose.onNodeWithText(texto(R.string.dialogo_no)).performClick()

        assertEquals(1, cancelacionesEliminar)
        assertEquals(0, confirmacionesEliminar)
    }

    @Test
    fun verDetalleMuestraLosCambiosConSuHoraYOcultarLosEsconde() {
        val historial: List<CambioEstado> = listOf(
            CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = momentoDe(hora = 9, minuto = 5)),
            CambioEstado(estado = EstadoPedido.EN_PREPARACION, momento = momentoDe(hora = 9, minuto = 20)),
            CambioEstado(estado = EstadoPedido.CANCELADO_EN_PREPARACION, momento = momentoDe(hora = 9, minuto = 41))
        )
        mostrar(crearPedido(EstadoPedido.CANCELADO_EN_PREPARACION).copiar(historial = historial))
        val lineas: List<String> = historial.map { cambio: CambioEstado ->
            "${texto(recursoEstado(cambio.estado))} · ${formatearHora(cambio.momento)}"
        }
        lineas.forEach { linea: String -> reglaCompose.onNodeWithText(linea).assertDoesNotExist() }

        reglaCompose.onNodeWithText(texto(R.string.boton_ver_detalle)).performScrollTo().performClick()

        lineas.forEach { linea: String -> reglaCompose.onNodeWithText(linea).performScrollTo().assertIsDisplayed() }
        reglaCompose.onNodeWithText(texto(R.string.boton_ocultar_detalle)).performScrollTo().performClick()
        lineas.forEach { linea: String -> reglaCompose.onNodeWithText(linea).assertDoesNotExist() }
        reglaCompose.onNodeWithText(texto(R.string.boton_ver_detalle)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun verDetalleMuestraLosIngredientesDeCadaPizza() {
        val napolitana: PizzaClasica = PizzaClasica(
            nombre = "Napolitana",
            precio = 10990.0,
            ingredientes = mapOf("Masa" to 1, "Tomate" to 150, "Orégano" to 2)
        )
        val items: List<ItemPedido> = listOf(
            ItemPedido(producto = pepperoni, cantidad = 2, tamano = TamanoPizza.FAMILIAR),
            ItemPedido(producto = napolitana, cantidad = 1, tamano = TamanoPizza.MEDIANA)
        )
        mostrar(crearPedido(EstadoPedido.RECEPCIONADO, items = items))
        val lineas: List<String> = listOf(
            "2 x ${pepperoni.nombre} (${texto(R.string.tamano_familiar)}): Masa, Pepperoni",
            "1 x ${napolitana.nombre}: Masa, Tomate, Orégano"
        )
        lineas.forEach { linea: String -> reglaCompose.onNodeWithText(linea).assertDoesNotExist() }

        reglaCompose.onNodeWithText(texto(R.string.boton_ver_detalle)).performScrollTo().performClick()

        lineas.forEach { linea: String -> reglaCompose.onNodeWithText(linea).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun preferenciasDeEntregaSeMuestranSoloSiElPedidoTieneNotas() {
        val notas: String = "Tocar el timbre dos veces"
        var notasMostradas: String? by mutableStateOf(notas)
        reglaCompose.setContent {
            PizzeriaAppTheme {
                PantallaDePrueba(pedidos = listOf(crearPedido(EstadoPedido.RECEPCIONADO, notas = notasMostradas)))
            }
        }
        val prefijo: String = contexto.getString(R.string.pedido_preferencias, "")

        reglaCompose.onNodeWithText(contexto.getString(R.string.pedido_preferencias, notas))
            .performScrollTo()
            .assertIsDisplayed()

        notasMostradas = null
        reglaCompose.waitForIdle()

        reglaCompose.onNodeWithText(prefijo, substring = true).assertDoesNotExist()
    }

    @Test
    fun tarjetaMuestraElTamanoFamiliarYNoLaMediana() {
        val items: List<ItemPedido> = listOf(
            ItemPedido(producto = pepperoni, cantidad = 2, tamano = TamanoPizza.FAMILIAR),
            ItemPedido(producto = pepperoni, cantidad = 1, tamano = TamanoPizza.MEDIANA)
        )
        mostrar(crearPedido(EstadoPedido.RECEPCIONADO, items = items))

        val esperado: String = "2 x ${pepperoni.nombre} (${texto(R.string.tamano_familiar)}), 1 x ${pepperoni.nombre}"
        reglaCompose.onNodeWithText(esperado).performScrollTo().assertIsDisplayed()
    }

    /** Momento, en milisegundos, de hoy a la hora indicada en la zona del dispositivo. */
    private fun momentoDe(hora: Int, minuto: Int): Long =
        LocalDate.now().atTime(hora, minuto).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
