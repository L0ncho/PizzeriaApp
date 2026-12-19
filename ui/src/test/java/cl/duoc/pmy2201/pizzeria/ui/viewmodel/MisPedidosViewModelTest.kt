package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.SesionRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.service.AsignacionRepartidorService
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import cl.duoc.pmy2201.pizzeria.service.ResultadoRegistro
import cl.duoc.pmy2201.pizzeria.ui.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.ui.RepartidorRepositoryFalso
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MisPedidosViewModelTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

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

    private val pedro: Cliente = Cliente(
        nombre = "Pedro Soto",
        telefono = "+56987654321",
        correo = "pedro@example.com",
        direccion = "Calle Falsa 456"
    )

    private val pedidoRepository: PedidoRepositoryEnMemoria =
        PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)

    private val sesionRepository: SesionRepositoryEnMemoria = SesionRepositoryEnMemoria()

    private val pedidoService: PedidoService = PedidoService(
        inventarioService = InventarioService(InventarioRepositoryFalso(mutableMapOf("Masa" to 20, "Pepperoni" to 1600))),
        asignacionRepartidorService = AsignacionRepartidorService(
            RepartidorRepositoryFalso(
                listOf(
                    Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = true, distanciaKm = 3.5)
                )
            )
        ),
        pedidoRepository = pedidoRepository,
        reloj = { 0L }
    )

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

    /** Crea el ViewModel y observa sus dos listas, como lo hace la pantalla. */
    private fun crearViewModel(): MisPedidosViewModel {
        val viewModel: MisPedidosViewModel = MisPedidosViewModel(
            pedidoService = pedidoService,
            pedidoRepository = pedidoRepository,
            sesionRepository = sesionRepository
        )
        observar(viewModel.enCurso)
        observar(viewModel.anteriores)
        return viewModel
    }

    private fun <T> observar(liveData: LiveData<T>) {
        val observador: Observer<T> = Observer { _: T -> }
        liveData.observeForever(observador)
        quitarObservadores.add { liveData.removeObserver(observador) }
    }

    private fun iniciarSesion(correo: String) {
        sesionRepository.iniciar(Cuenta(correo = correo, rol = Rol.CLIENTE, sal = "", hash = ""))
    }

    /** Registra un pedido de un Pepperoni para [cliente] con el servicio y lo retorna. */
    private fun registrarPedido(cliente: Cliente): Pedido {
        val items: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = 1))
        val resultado: ResultadoRegistro = pedidoService.registrarPedido(cliente = cliente, items = items, notas = null)
        return assertIs<ResultadoRegistro.Registrado>(resultado).pedido
    }

    private fun avanzar(idPedido: Int, veces: Int) {
        repeat(veces) { assertIs<ResultadoCambioEstado.Actualizado>(pedidoService.avanzarEstado(idPedido)) }
    }

    private fun ids(pedidos: List<Pedido>?): List<Int> = pedidos.orEmpty().map { pedido: Pedido -> pedido.idPedido }

    @Test
    fun separaLosPedidosEnCursoDeLosAnteriores() = runTest(dispatcher) {
        iniciarSesion("ana@example.com")
        val recepcionado: Pedido = registrarPedido(ana)
        val entregado: Pedido = registrarPedido(ana)
        avanzar(idPedido = entregado.idPedido, veces = 3)
        val cancelado: Pedido = registrarPedido(ana)
        assertIs<ResultadoCambioEstado.Actualizado>(pedidoService.cancelar(cancelado.idPedido))
        val enPreparacion: Pedido = registrarPedido(ana)
        avanzar(idPedido = enPreparacion.idPedido, veces = 1)

        val viewModel: MisPedidosViewModel = crearViewModel()
        runCurrent()

        assertEquals(listOf(enPreparacion.idPedido, recepcionado.idPedido), ids(viewModel.enCurso.value))
        assertEquals(listOf(cancelado.idPedido, entregado.idPedido), ids(viewModel.anteriores.value))
    }

    @Test
    fun muestraSoloLosPedidosDelCorreoDeLaSesion() = runTest(dispatcher) {
        iniciarSesion("ana@example.com")
        val deAna: Pedido = registrarPedido(ana)
        val dePedro: Pedido = registrarPedido(pedro)
        avanzar(idPedido = dePedro.idPedido, veces = 3)

        val viewModel: MisPedidosViewModel = crearViewModel()
        runCurrent()

        assertEquals(listOf(deAna.idPedido), ids(viewModel.enCurso.value))
        assertTrue(viewModel.anteriores.value.orEmpty().isEmpty())
    }

    @Test
    fun seActualizaAlAvanzarUnPedido() = runTest(dispatcher) {
        iniciarSesion("ana@example.com")
        val viewModel: MisPedidosViewModel = crearViewModel()
        runCurrent()
        val pedido: Pedido = registrarPedido(ana)
        runCurrent()
        assertEquals(listOf(pedido.idPedido), ids(viewModel.enCurso.value))

        avanzar(idPedido = pedido.idPedido, veces = 1)
        runCurrent()
        assertEquals(EstadoPedido.EN_PREPARACION, viewModel.enCurso.value.orEmpty().single().estado)

        avanzar(idPedido = pedido.idPedido, veces = 2)
        runCurrent()
        assertTrue(viewModel.enCurso.value.orEmpty().isEmpty())
        assertEquals(EstadoPedido.ENTREGADO, viewModel.anteriores.value.orEmpty().single().estado)
    }

    @Test
    fun sinSesionNoMuestraPedidos() = runTest(dispatcher) {
        registrarPedido(ana)

        val viewModel: MisPedidosViewModel = crearViewModel()
        runCurrent()

        assertTrue(viewModel.enCurso.value.orEmpty().isEmpty())
        assertTrue(viewModel.anteriores.value.orEmpty().isEmpty())
    }
}
