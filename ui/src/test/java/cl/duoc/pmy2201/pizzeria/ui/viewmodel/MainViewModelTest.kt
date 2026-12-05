package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.service.AsignacionRepartidorService
import cl.duoc.pmy2201.pizzeria.service.ClienteService
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import cl.duoc.pmy2201.pizzeria.ui.EtapaCarga
import cl.duoc.pmy2201.pizzeria.ui.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.ui.Pantalla
import cl.duoc.pmy2201.pizzeria.ui.ProductoRepositoryFalso
import cl.duoc.pmy2201.pizzeria.ui.RepartidorRepositoryFalso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    private val duracionEtapa: Long = 1000L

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

    private val resumenVacio: ResumenDia = ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null)

    private val clienteRepository: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()

    private val pedidoRepository: PedidoRepositoryEnMemoria =
        PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)

    /** Guarda cada resumen que emite el ViewModel; se registra con [observarResumen]. */
    private val resumenesEmitidos: MutableList<ResumenDia> = mutableListOf()

    private val observadorResumen: Observer<ResumenDia> = Observer { resumen: ResumenDia ->
        resumenesEmitidos.add(resumen)
    }

    @BeforeTest
    fun configurarDispatcherPrincipal() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun restaurarDispatcherPrincipal() {
        Dispatchers.resetMain()
    }

    private fun crearViewModel(): MainViewModel {
        val inventarioRepository: InventarioRepository = InventarioRepositoryFalso(
            mutableMapOf("Masa" to 20, "Pepperoni" to 800)
        )
        val repartidorRepository: RepartidorRepository = RepartidorRepositoryFalso(
            listOf(
                Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = true, distanciaKm = 3.5)
            )
        )
        val clienteService: ClienteService = ClienteService(clienteRepository)
        val pedidoService: PedidoService = PedidoService(
            inventarioService = InventarioService(inventarioRepository),
            asignacionRepartidorService = AsignacionRepartidorService(repartidorRepository),
            pedidoRepository = pedidoRepository
        )
        return MainViewModel(
            productoRepository = ProductoRepositoryFalso(listOf(pepperoni)),
            inventarioRepository = inventarioRepository,
            repartidorRepository = repartidorRepository,
            clienteRepository = clienteRepository,
            pedidoRepository = pedidoRepository,
            registroPedidoService = RegistroPedidoService(clienteService = clienteService, pedidoService = pedidoService),
            dispatcherCarga = dispatcher,
            duracionMinimaEtapaMillis = duracionEtapa
        )
    }

    /** [MainViewModel.resumen] viene de un flujo y solo emite con un observador activo. */
    private fun observarResumen(viewModel: MainViewModel) {
        viewModel.resumen.observeForever(observadorResumen)
    }

    @Test
    fun etapaParteEnCargandoDatosYAvanzaHastaListaTrasCadaDuracionMinima() = runTest(dispatcher) {
        val viewModel: MainViewModel = crearViewModel()

        assertEquals(EtapaCarga.CARGANDO_DATOS, viewModel.etapaCarga.value)

        runCurrent()
        advanceTimeBy(duracionEtapa - 1)
        runCurrent()
        assertEquals(EtapaCarga.CARGANDO_DATOS, viewModel.etapaCarga.value)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(EtapaCarga.GENERANDO_RESUMEN, viewModel.etapaCarga.value)

        advanceTimeBy(duracionEtapa)
        runCurrent()
        assertEquals(EtapaCarga.LISTA, viewModel.etapaCarga.value)
    }

    @Test
    fun mientrasLaEtapaNoEsListaCargandoSigueEnTrue() = runTest(dispatcher) {
        val viewModel: MainViewModel = crearViewModel()

        runCurrent()
        assertEquals(EtapaCarga.CARGANDO_DATOS, viewModel.etapaCarga.value)
        assertEquals(true, viewModel.cargando.value)

        advanceTimeBy(duracionEtapa)
        runCurrent()
        assertEquals(EtapaCarga.GENERANDO_RESUMEN, viewModel.etapaCarga.value)
        assertEquals(true, viewModel.cargando.value)

        advanceTimeBy(duracionEtapa)
        runCurrent()
        assertEquals(EtapaCarga.LISTA, viewModel.etapaCarga.value)
        assertEquals(false, viewModel.cargando.value)
    }

    @Test
    fun alTerminarLaCargaElResumenEstaEnCeroYSinUltimoCliente() = runTest(dispatcher) {
        val viewModel: MainViewModel = crearViewModel()
        observarResumen(viewModel)

        advanceUntilIdle()

        assertEquals(false, viewModel.cargando.value)
        assertEquals(resumenVacio, viewModel.resumen.value)
        viewModel.resumen.removeObserver(observadorResumen)
    }

    @Test
    fun pantallaActualParteEnInicioYNavegarALaCambia() = runTest(dispatcher) {
        val viewModel: MainViewModel = crearViewModel()

        assertEquals(Pantalla.INICIO, viewModel.pantallaActual.value)

        viewModel.navegarA(Pantalla.CLIENTES)

        assertEquals(Pantalla.CLIENTES, viewModel.pantallaActual.value)
    }

    @Test
    fun resumenSeActualizaAlAgregarClienteOPedidoEnLosRepositorios() = runTest(dispatcher) {
        val viewModel: MainViewModel = crearViewModel()
        observarResumen(viewModel)
        advanceUntilIdle()
        assertEquals(listOf(resumenVacio), resumenesEmitidos)

        clienteRepository.agregar(ana)
        runCurrent()
        assertEquals(
            ResumenDia(totalClientes = 1, totalPedidos = 0, nombreUltimoCliente = "Ana Pérez"),
            viewModel.resumen.value
        )

        pedidoRepository.agregar(
            Pedido(
                idPedido = 1,
                cliente = ana,
                items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
                notas = null
            )
        )
        runCurrent()
        assertEquals(
            ResumenDia(totalClientes = 1, totalPedidos = 1, nombreUltimoCliente = "Ana Pérez"),
            viewModel.resumen.value
        )
        assertEquals(3, resumenesEmitidos.size)
        viewModel.resumen.removeObserver(observadorResumen)
    }
}
