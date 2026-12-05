package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.ui.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.ui.ProductoRepositoryFalso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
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
class ConsultaViewModelTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    /** Pide Tomate, que no está en el inventario de prueba, así que nunca está disponible. */
    private val napolitana: PizzaClasica = PizzaClasica(
        nombre = "Napolitana",
        precio = 10990.0,
        ingredientes = mapOf("Masa" to 1, "Tomate" to 150)
    )

    private val ana: Cliente = Cliente(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123"
    )

    private val pedro: Cliente = Cliente(
        nombre = "Pedro Soto",
        telefono = "+56987654321",
        correo = "pedro@example.com",
        direccion = "Calle Falsa 456"
    )

    private val inventarioRepository: InventarioRepositoryFalso = InventarioRepositoryFalso(
        mutableMapOf("Masa" to 20, "Pepperoni" to 800)
    )

    private val clienteRepository: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()

    private val pedidoRepository: PedidoRepositoryEnMemoria =
        PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)

    /** Quita los observadores registrados con [observar]; se ejecutan al terminar cada prueba. */
    private val quitarObservadores: MutableList<() -> Unit> = mutableListOf()

    @BeforeTest
    fun configurarDispatcherPrincipal() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun restaurarDispatcherPrincipal() {
        quitarObservadores.forEach { quitar: () -> Unit -> quitar() }
        Dispatchers.resetMain()
    }

    private fun crearViewModel(): ConsultaViewModel = ConsultaViewModel(
        productoRepository = ProductoRepositoryFalso(listOf(pepperoni, napolitana)),
        inventarioRepository = inventarioRepository,
        clienteRepository = clienteRepository,
        pedidoRepository = pedidoRepository,
        inventarioService = InventarioService(inventarioRepository)
    )

    /** Los `LiveData` del ViewModel vienen de flujos y solo emiten con un observador activo. */
    private fun <T> observar(liveData: LiveData<T>) {
        val observador: Observer<T> = Observer { _: T -> }
        liveData.observeForever(observador)
        quitarObservadores.add { liveData.removeObserver(observador) }
    }

    private fun crearPedido(idPedido: Int, cliente: Cliente): Pedido = Pedido(
        idPedido = idPedido,
        cliente = cliente,
        items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
        notas = null
    )

    @Test
    fun productosMuestraLosProductosDelRepositorio() = runTest(dispatcher) {
        val viewModel: ConsultaViewModel = crearViewModel()
        observar(viewModel.productos)

        runCurrent()

        assertEquals(listOf<Producto>(pepperoni, napolitana), viewModel.productos.value)
    }

    @Test
    fun disponibilidadMarcaTrueElProductoQueAlcanzaYFalseElQueNo() = runTest(dispatcher) {
        val viewModel: ConsultaViewModel = crearViewModel()
        observar(viewModel.disponibilidad)

        runCurrent()

        assertEquals(mapOf<Producto, Boolean>(pepperoni to true, napolitana to false), viewModel.disponibilidad.value)
    }

    @Test
    fun agotarUnIngredienteEnElRepositorioDejaSuProductoNoDisponible() = runTest(dispatcher) {
        val viewModel: ConsultaViewModel = crearViewModel()
        observar(viewModel.disponibilidad)
        runCurrent()

        inventarioRepository.actualizar(mapOf("Pepperoni" to 50))
        runCurrent()

        assertEquals(mapOf<Producto, Boolean>(pepperoni to false, napolitana to false), viewModel.disponibilidad.value)
    }

    @Test
    fun pedidosYClientesAgregadosEnLosRepositoriosSeMuestranEnOrdenDeRegistro() = runTest(dispatcher) {
        val viewModel: ConsultaViewModel = crearViewModel()
        observar(viewModel.pedidos)
        observar(viewModel.clientes)
        runCurrent()
        val primerPedido: Pedido = crearPedido(idPedido = 1, cliente = pedro)
        val segundoPedido: Pedido = crearPedido(idPedido = 2, cliente = ana)

        clienteRepository.agregar(pedro)
        pedidoRepository.agregar(primerPedido)
        clienteRepository.agregar(ana)
        pedidoRepository.agregar(segundoPedido)
        runCurrent()

        assertEquals(listOf(primerPedido, segundoPedido), viewModel.pedidos.value)
        assertEquals(listOf(pedro, ana), viewModel.clientes.value)
    }
}
