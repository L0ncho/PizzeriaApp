package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.InventarioRepositoryCsv
import cl.duoc.pmy2201.pizzeria.data.LectorCsv
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepositoryCsv
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepositoryCsv
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.service.AsignacionRepartidorService
import cl.duoc.pmy2201.pizzeria.service.ClienteService
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ConsultaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RegistroViewModel
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda
import org.junit.Rule
import org.junit.Test

/**
 * Prueba de punta a punta de [AppPizzeria]: recorre Inicio → Nuevo pedido (datos del cliente, Continuar,
 * 1 pizza y Registrar) → Inicio, donde el último cliente es el recién registrado → Pedidos, donde aparece
 * su pedido.
 *
 * No usa repositorios falsos ni datos simulados: los tres ViewModels, los servicios y los repositorios son
 * los reales, armados igual que en `ContenedorDependencias`. La única diferencia es que el [LectorCsv] lee
 * CSV escritos en la prueba en vez de los assets de la app. Así se comprueba la comunicación completa:
 * la vista avisa el evento al ViewModel, el ViewModel lo delega al servicio, el servicio guarda en el
 * repositorio y el cambio llega por el repositorio compartido a los otros ViewModels y a sus vistas.
 *
 * La carga inicial corre en `Dispatchers.IO` y las pantallas aparecen con Fade In, por eso cada paso espera
 * con `waitUntil` a que aparezca el texto de la pantalla siguiente en vez de suponer que ya está.
 */
class AppPizzeriaTest {

    @get:Rule
    val reglaCompose: ComposeContentTestRule = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Archivos CSV de prueba, con el mismo formato que los de los assets de la app. */
    private val archivos: Map<String, String> = mapOf(
        "pizzas.csv" to """
            nombre;precio;tipo
            Pizza Prueba;10000;Clasica
            Pizza Prueba Especial;12000;Especial
        """.trimIndent(),
        "recetas.csv" to """
            pizza;ingrediente;cantidad
            Pizza Prueba;Masa;1
            Pizza Prueba;Queso;100
            Pizza Prueba Especial;Masa;1
            Pizza Prueba Especial;Queso;100
        """.trimIndent(),
        "inventario.csv" to """
            ingrediente;cantidad;unidad
            Masa;20;unidades
            Queso;5000;g
        """.trimIndent(),
        "repartidores.csv" to """
            id;nombre;telefono;disponible;distanciaKm
            1;Repartidor Prueba;+56911111111;true;1.0
        """.trimIndent()
    )

    private val lectorCsv: LectorCsv = LectorCsv(abrirArchivo = { nombre: String ->
        archivos[nombre]?.byteInputStream(Charsets.UTF_8)
    })

    private val productoRepository: ProductoRepository = ProductoRepositoryCsv(lectorCsv)
    private val inventarioRepository: InventarioRepository = InventarioRepositoryCsv(lectorCsv)
    private val repartidorRepository: RepartidorRepository = RepartidorRepositoryCsv(lectorCsv)
    private val clienteRepository: ClienteRepository = ClienteRepositoryEnMemoria()
    private val pedidoRepository: PedidoRepository =
        PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)

    private val inventarioService: InventarioService = InventarioService(inventarioRepository)
    private val registroPedidoService: RegistroPedidoService = RegistroPedidoService(
        clienteService = ClienteService(clienteRepository),
        pedidoService = PedidoService(
            inventarioService = inventarioService,
            asignacionRepartidorService = AsignacionRepartidorService(repartidorRepository),
            pedidoRepository = pedidoRepository
        )
    )

    /** Espera, hasta [TIEMPO_ESPERA_MILLIS], a que exista al menos un nodo con exactamente [texto]. */
    private fun esperarTexto(texto: String) {
        reglaCompose.waitUntil(timeoutMillis = TIEMPO_ESPERA_MILLIS) {
            reglaCompose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun registrarPedidoDesdeElFormularioSeVeEnInicioYEnPedidos() {
        val mainViewModel: MainViewModel = MainViewModel(
            productoRepository = productoRepository,
            inventarioRepository = inventarioRepository,
            repartidorRepository = repartidorRepository,
            clienteRepository = clienteRepository,
            pedidoRepository = pedidoRepository,
            registroPedidoService = registroPedidoService,
            duracionMinimaEtapaMillis = 0L
        )
        val registroViewModel: RegistroViewModel = RegistroViewModel(
            productoRepository = productoRepository,
            inventarioRepository = inventarioRepository,
            inventarioService = inventarioService,
            registroPedidoService = registroPedidoService
        )
        val consultaViewModel: ConsultaViewModel = ConsultaViewModel(
            productoRepository = productoRepository,
            inventarioRepository = inventarioRepository,
            clienteRepository = clienteRepository,
            pedidoRepository = pedidoRepository,
            inventarioService = inventarioService
        )
        reglaCompose.setContent {
            PizzeriaAppTheme {
                AppPizzeria(
                    mainViewModel = mainViewModel,
                    registroViewModel = registroViewModel,
                    consultaViewModel = consultaViewModel
                )
            }
        }
        val tituloResumen: String = contexto.getString(R.string.titulo_resumen)
        val tituloDatosCliente: String = contexto.getString(R.string.titulo_datos_cliente)

        esperarTexto(tituloResumen)
        reglaCompose.onNodeWithText(contexto.getString(R.string.seccion_nuevo_pedido)).performClick()

        esperarTexto(tituloDatosCliente)
        reglaCompose.onNodeWithText(contexto.getString(R.string.campo_nombre)).performTextInput(NOMBRE_CLIENTE)
        reglaCompose.onNodeWithText(contexto.getString(R.string.campo_telefono)).performTextInput("+56912345678")
        reglaCompose.onNodeWithText(contexto.getString(R.string.campo_direccion)).performTextInput("Calle Prueba 123")
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_continuar)).performScrollTo().performClick()

        esperarTexto(contexto.getString(R.string.titulo_elegir_pizza))
        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.agregar_pizza, "Pizza Prueba"))
            .performScrollTo()
            .performClick()
        reglaCompose.onNodeWithText(contexto.getString(R.string.boton_registrar)).performScrollTo().performClick()

        // El formulario vuelve al paso 1 solo cuando el pedido quedó registrado.
        esperarTexto(tituloDatosCliente)
        reglaCompose.onNodeWithContentDescription(contexto.getString(R.string.descripcion_volver)).performClick()

        esperarTexto(tituloResumen)
        esperarTexto(NOMBRE_CLIENTE)
        reglaCompose.onNodeWithText(NOMBRE_CLIENTE).assertIsDisplayed()

        reglaCompose.onNodeWithText(contexto.getString(R.string.seccion_pedidos)).performClick()

        esperarTexto(contexto.getString(R.string.titulo_pedidos))
        // El total se toma del pedido guardado porque depende de la fecha (promociones).
        val pedido: Pedido = pedidoRepository.pedidos.value.single()
        val lineaPedido: String = contexto.getString(
            R.string.pedido_linea,
            pedido.idPedido,
            NOMBRE_CLIENTE,
            FormatoMoneda.formatear(pedido.calcularTotal().total)
        )
        esperarTexto(lineaPedido)
        reglaCompose.onNodeWithText(lineaPedido).assertIsDisplayed()
    }

    private companion object {
        const val TIEMPO_ESPERA_MILLIS: Long = 5000L
        const val NOMBRE_CLIENTE: String = "Cliente Prueba"
    }
}
