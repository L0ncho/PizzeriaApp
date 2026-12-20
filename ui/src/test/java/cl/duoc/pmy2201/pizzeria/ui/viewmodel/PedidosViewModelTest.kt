package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.service.AsignacionRepartidorService
import cl.duoc.pmy2201.pizzeria.service.FiltroPedidos
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import cl.duoc.pmy2201.pizzeria.service.ResultadoEliminacionPedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoRegistro
import cl.duoc.pmy2201.pizzeria.ui.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.ui.PedidoRepositoryQueFallaFalso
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PedidosViewModelTest {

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

    private val inventarioRepository: InventarioRepositoryFalso = InventarioRepositoryFalso(
        mutableMapOf("Masa" to 20, "Pepperoni" to 800)
    )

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

    private fun crearRepartidores(disponible: Boolean): RepartidorRepositoryFalso = RepartidorRepositoryFalso(
        listOf(
            Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = disponible, distanciaKm = 3.5)
        )
    )

    private fun crearPedidoService(
        repartidorRepository: RepartidorRepositoryFalso,
        pedidos: PedidoRepository = pedidoRepository
    ): PedidoService = PedidoService(
        inventarioService = InventarioService(inventarioRepository),
        asignacionRepartidorService = AsignacionRepartidorService(repartidorRepository),
        pedidoRepository = pedidos,
        reloj = { 0L }
    )

    private fun crearViewModel(
        repartidorRepository: RepartidorRepositoryFalso = crearRepartidores(disponible = true),
        pedidoService: PedidoService = crearPedidoService(repartidorRepository),
        pedidos: PedidoRepository = pedidoRepository
    ): PedidosViewModel = PedidosViewModel(
        pedidoRepository = pedidos,
        repartidorRepository = repartidorRepository,
        pedidoService = pedidoService
    )

    /** Servicio y ViewModel sobre [PedidoRepositoryQueFallaFalso], con un pedido Recepcionado ya registrado. */
    private class EscenarioConFallo(val pedidoService: PedidoService, val viewModel: PedidosViewModel, val pedido: Pedido)

    private fun crearEscenarioConFallo(): EscenarioConFallo {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidos: PedidoRepositoryQueFallaFalso = PedidoRepositoryQueFallaFalso()
        val pedidoService: PedidoService = crearPedidoService(repartidorRepository = repartidores, pedidos = pedidos)
        val items: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = 1))
        val registro: ResultadoRegistro = pedidoService.registrarPedido(cliente = ana, items = items, notas = null)
        return EscenarioConFallo(
            pedidoService = pedidoService,
            viewModel = crearViewModel(repartidorRepository = repartidores, pedidoService = pedidoService, pedidos = pedidos),
            pedido = assertIs<ResultadoRegistro.Registrado>(registro).pedido
        )
    }

    /** Los `LiveData` del ViewModel vienen de flujos y solo emiten con un observador activo. */
    private fun <T> observar(liveData: LiveData<T>) {
        val observador: Observer<T> = Observer { _: T -> }
        liveData.observeForever(observador)
        quitarObservadores.add { liveData.removeObserver(observador) }
    }

    /** Registra un pedido de un Pepperoni con [pedidoService], así descuenta el inventario como en la app. */
    private fun registrarPedido(pedidoService: PedidoService): Pedido {
        val items: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = 1))
        pedidoService.registrarPedido(cliente = ana, items = items, notas = null)
        return pedidoRepository.pedidos.value.last()
    }

    @Test
    fun pedidosReflejaLosPedidosDelRepositorio() = runTest(dispatcher) {
        val viewModel: PedidosViewModel = crearViewModel()
        observar(viewModel.pedidos)
        runCurrent()
        val pedido: Pedido = Pedido(
            idPedido = 1,
            cliente = ana,
            items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
            notas = null
        )

        pedidoRepository.agregar(pedido)
        runCurrent()

        assertEquals(listOf(pedido), viewModel.pedidos.value)
    }

    @Test
    fun pedidosAgregadosEnElRepositorioSeMuestranEnOrdenDeRegistro() = runTest(dispatcher) {
        val viewModel: PedidosViewModel = crearViewModel()
        observar(viewModel.pedidos)
        runCurrent()
        val items: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = 1))
        val primerPedido: Pedido = Pedido(idPedido = 1, cliente = pedro, items = items, notas = null)
        val segundoPedido: Pedido = Pedido(idPedido = 2, cliente = ana, items = items, notas = null)

        pedidoRepository.agregar(primerPedido)
        pedidoRepository.agregar(segundoPedido)
        runCurrent()

        assertEquals(listOf(primerPedido, segundoPedido), viewModel.pedidos.value)
    }

    @Test
    fun avanzarPublicaElPedidoEnSuNuevoEstado() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        observar(viewModel.pedidos)
        val pedido: Pedido = registrarPedido(pedidoService)

        viewModel.avanzar(pedido.idPedido)
        runCurrent()

        val actualizado: ResultadoCambioEstado.Actualizado =
            assertIs<ResultadoCambioEstado.Actualizado>(viewModel.ultimoResultado.value)
        assertEquals(EstadoPedido.EN_PREPARACION, actualizado.pedido.estado)
        assertEquals(EstadoPedido.EN_PREPARACION, viewModel.pedidos.value?.single()?.estado)
    }

    @Test
    fun avanzarAEnCaminoSinRepartidorPublicaSinRepartidor() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = false)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        observar(viewModel.pedidos)
        val pedido: Pedido = registrarPedido(pedidoService)
        viewModel.avanzar(pedido.idPedido)

        viewModel.avanzar(pedido.idPedido)
        runCurrent()

        assertEquals(ResultadoCambioEstado.SinRepartidor, viewModel.ultimoResultado.value)
        assertEquals(EstadoPedido.EN_PREPARACION, viewModel.pedidos.value?.single()?.estado)
    }

    @Test
    fun cancelarEnRecepcionPublicaActualizado() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)

        viewModel.cancelar(pedido.idPedido)

        val actualizado: ResultadoCambioEstado.Actualizado =
            assertIs<ResultadoCambioEstado.Actualizado>(viewModel.ultimoResultado.value)
        assertEquals(EstadoPedido.CANCELADO_EN_RECEPCION, actualizado.pedido.estado)
        assertEquals(mapOf("Masa" to 20, "Pepperoni" to 800), inventarioRepository.inventario.value)
    }

    @Test
    fun hayRepartidorDisponibleCambiaAlAsignarYAlLiberar() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        observar(viewModel.hayRepartidorDisponible)
        runCurrent()
        assertEquals(true, viewModel.hayRepartidorDisponible.value)
        val pedido: Pedido = registrarPedido(pedidoService)
        viewModel.avanzar(pedido.idPedido)

        viewModel.avanzar(pedido.idPedido)
        runCurrent()
        val alAsignar: Boolean? = viewModel.hayRepartidorDisponible.value

        viewModel.avanzar(pedido.idPedido)
        runCurrent()
        val alLiberar: Boolean? = viewModel.hayRepartidorDisponible.value

        assertEquals(false, alAsignar)
        assertEquals(true, alLiberar)
    }

    @Test
    fun mensajeMostradoDejaElResultadoEnNull() = runTest(dispatcher) {
        val viewModel: PedidosViewModel = crearViewModel()
        viewModel.avanzar(idPedido = 99)
        assertEquals(ResultadoCambioEstado.NoEncontrado, viewModel.ultimoResultado.value)

        viewModel.mensajeMostrado()

        assertNull(viewModel.ultimoResultado.value)
    }

    @Test
    fun avanzarAEnCaminoPublicaRepartoPorIniciar() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)
        viewModel.avanzar(pedido.idPedido)

        viewModel.avanzar(pedido.idPedido)

        assertEquals(pedido.idPedido, viewModel.repartoPorIniciar.value)
    }

    @Test
    fun avanzarAOtrosEstadosNoPublicaRepartoPorIniciar() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)

        viewModel.avanzar(pedido.idPedido)
        val alPasarAPreparacion: Int? = viewModel.repartoPorIniciar.value
        viewModel.avanzar(pedido.idPedido)
        viewModel.repartoIniciado()
        viewModel.avanzar(pedido.idPedido)
        val alEntregar: Int? = viewModel.repartoPorIniciar.value

        assertNull(alPasarAPreparacion)
        assertEquals(EstadoPedido.ENTREGADO, pedidoService.buscarPorId(pedido.idPedido)?.estado)
        assertNull(alEntregar)
    }

    @Test
    fun avanzarSinRepartidorNoPublicaRepartoPorIniciar() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = false)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)
        viewModel.avanzar(pedido.idPedido)

        viewModel.avanzar(pedido.idPedido)

        assertEquals(ResultadoCambioEstado.SinRepartidor, viewModel.ultimoResultado.value)
        assertNull(viewModel.repartoPorIniciar.value)
    }

    @Test
    fun repartoIniciadoDejaRepartoPorIniciarEnNull() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)
        viewModel.avanzar(pedido.idPedido)
        viewModel.avanzar(pedido.idPedido)

        viewModel.repartoIniciado()

        assertNull(viewModel.repartoPorIniciar.value)
    }

    @Test
    fun destacarUnPedidoExistenteLoPublica() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)

        viewModel.destacar(pedido.idPedido)

        assertEquals(pedido.idPedido, viewModel.pedidoDestacado.value)
        assertNull(viewModel.ultimoResultado.value)
    }

    @Test
    fun destacarUnPedidoInexistentePublicaNoEncontradoYDejaNull() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)
        viewModel.destacar(pedido.idPedido)

        viewModel.destacar(idPedido = 99)

        assertEquals(ResultadoCambioEstado.NoEncontrado, viewModel.ultimoResultado.value)
        assertNull(viewModel.pedidoDestacado.value)
    }

    @Test
    fun destacarNullPublicaNoEncontradoYDejaNull() = runTest(dispatcher) {
        val viewModel: PedidosViewModel = crearViewModel()

        viewModel.destacar(idPedido = null)

        assertEquals(ResultadoCambioEstado.NoEncontrado, viewModel.ultimoResultado.value)
        assertNull(viewModel.pedidoDestacado.value)
    }

    @Test
    fun cambiarFiltroRecalculaLaListaDeInmediato() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val recepcionado: Pedido = registrarPedido(pedidoService)
        val cancelado: Pedido = registrarPedido(pedidoService)
        pedidoService.cancelar(cancelado.idPedido)

        viewModel.cambiarFiltro(FiltroPedidos.CANCELADOS)
        val cancelados: List<Int> = ids(viewModel.pedidos.value)
        viewModel.cambiarFiltro(FiltroPedidos.EN_CURSO)
        val enCurso: List<Int> = ids(viewModel.pedidos.value)

        assertEquals(listOf(cancelado.idPedido), cancelados)
        assertEquals(listOf(recepcionado.idPedido), enCurso)
        assertEquals(FiltroPedidos.EN_CURSO, viewModel.filtro.value)
    }

    @Test
    fun cambiarBusquedaFiltraPorNombreOTelefonoDeInmediato() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val deAna: Pedido = registrarPedido(pedidoService)
        val dePedro: Pedido = registrarPedidoDe(pedidoService = pedidoService, cliente = pedro)

        viewModel.cambiarBusqueda(" PEDRO so ")
        val porNombre: List<Int> = ids(viewModel.pedidos.value)
        viewModel.cambiarBusqueda("3171")
        val porTelefono: List<Int> = ids(viewModel.pedidos.value)

        assertEquals(listOf(dePedro.idPedido), porNombre)
        assertEquals(listOf(deAna.idPedido), porTelefono)
        assertEquals("3171", viewModel.busqueda.value)
    }

    @Test
    fun laListaSeActualizaConUnPedidoNuevoSegunElFiltro() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        viewModel.cambiarFiltro(FiltroPedidos.EN_CURSO)
        runCurrent()
        assertTrue(viewModel.pedidos.value.orEmpty().isEmpty())

        val nuevo: Pedido = registrarPedido(pedidoService)
        runCurrent()
        val conElNuevo: List<Int> = ids(viewModel.pedidos.value)
        pedidoService.cancelar(nuevo.idPedido)
        runCurrent()

        assertEquals(listOf(nuevo.idPedido), conElNuevo)
        assertTrue(viewModel.pedidos.value.orEmpty().isEmpty())
    }

    @Test
    fun confirmarEliminarPedidoEntregadoLoQuitaYPublicaEliminado() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)
        repeat(3) { pedidoService.avanzarEstado(pedido.idPedido) }
        assertEquals(EstadoPedido.ENTREGADO, pedidoService.buscarPorId(pedido.idPedido)?.estado)

        viewModel.pedirEliminar(pedido.idPedido)
        val pendiente: Int? = viewModel.pedidoAEliminar.value
        viewModel.confirmarEliminar()

        assertEquals(pedido.idPedido, pendiente)
        assertNull(viewModel.pedidoAEliminar.value)
        assertEquals(ResultadoEliminacionPedido.Eliminado, viewModel.avisoEliminacion.value)
        assertTrue(viewModel.pedidos.value.orEmpty().isEmpty())
        assertNull(pedidoService.buscarPorId(pedido.idPedido))
    }

    @Test
    fun cancelarEliminarLimpiaElPendienteSinEliminar() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)
        pedidoService.cancelar(pedido.idPedido)
        viewModel.pedirEliminar(pedido.idPedido)

        viewModel.cancelarEliminar()
        viewModel.confirmarEliminar()

        assertNull(viewModel.pedidoAEliminar.value)
        assertNull(viewModel.avisoEliminacion.value)
        assertEquals(EstadoPedido.CANCELADO_EN_RECEPCION, pedidoService.buscarPorId(pedido.idPedido)?.estado)
    }

    @Test
    fun confirmarEliminarPedidoEnCursoPublicaEnCursoYLoConserva() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)

        viewModel.pedirEliminar(pedido.idPedido)
        viewModel.confirmarEliminar()

        assertEquals(ResultadoEliminacionPedido.EnCurso, viewModel.avisoEliminacion.value)
        assertNull(viewModel.pedidoAEliminar.value)
        assertEquals(listOf(pedido.idPedido), ids(viewModel.pedidos.value))
    }

    @Test
    fun mensajeMostradoLimpiaElAvisoDeEliminacion() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)
        viewModel.pedirEliminar(pedido.idPedido)
        viewModel.confirmarEliminar()
        assertEquals(ResultadoEliminacionPedido.EnCurso, viewModel.avisoEliminacion.value)

        viewModel.mensajeMostrado()

        assertNull(viewModel.avisoEliminacion.value)
    }

    @Test
    fun destacarConIdVuelveATodosConBusquedaVaciaYMuestraElPedido() = runTest(dispatcher) {
        val repartidores: RepartidorRepositoryFalso = crearRepartidores(disponible = true)
        val pedidoService: PedidoService = crearPedidoService(repartidores)
        val viewModel: PedidosViewModel = crearViewModel(repartidores, pedidoService)
        val pedido: Pedido = registrarPedido(pedidoService)
        viewModel.cambiarFiltro(FiltroPedidos.CANCELADOS)
        viewModel.cambiarBusqueda("Pedro")
        assertTrue(viewModel.pedidos.value.orEmpty().isEmpty())

        viewModel.destacar(pedido.idPedido)

        assertEquals(FiltroPedidos.TODOS, viewModel.filtro.value)
        assertEquals("", viewModel.busqueda.value)
        assertEquals(listOf(pedido.idPedido), ids(viewModel.pedidos.value))
        assertEquals(pedido.idPedido, viewModel.pedidoDestacado.value)
    }

    @Test
    fun destacarNullNoCambiaFiltroNiBusqueda() = runTest(dispatcher) {
        val viewModel: PedidosViewModel = crearViewModel()
        viewModel.cambiarFiltro(FiltroPedidos.ENTREGADOS)
        viewModel.cambiarBusqueda("ana")

        viewModel.destacar(idPedido = null)

        assertEquals(FiltroPedidos.ENTREGADOS, viewModel.filtro.value)
        assertEquals("ana", viewModel.busqueda.value)
        assertEquals(ResultadoCambioEstado.NoEncontrado, viewModel.ultimoResultado.value)
    }

    @Test
    fun avanzarConErrorDelServicioPublicaElAvisoDeFalloSinCerrarse() = runTest(dispatcher) {
        val escenario: EscenarioConFallo = crearEscenarioConFallo()
        val viewModel: PedidosViewModel = escenario.viewModel
        val alCrear: Boolean? = viewModel.falloActualizacion.value

        viewModel.avanzar(escenario.pedido.idPedido)

        assertEquals(false, alCrear)
        assertEquals(true, viewModel.falloActualizacion.value)
        assertNull(viewModel.ultimoResultado.value)
        assertNull(viewModel.repartoPorIniciar.value)
        assertEquals(EstadoPedido.RECEPCIONADO, escenario.pedidoService.buscarPorId(escenario.pedido.idPedido)?.estado)
    }

    @Test
    fun cancelarConErrorDelServicioPublicaElAvisoDeFallo() = runTest(dispatcher) {
        val escenario: EscenarioConFallo = crearEscenarioConFallo()
        val inventarioAntes: Map<String, Int> = inventarioRepository.inventario.value

        escenario.viewModel.cancelar(escenario.pedido.idPedido)

        assertEquals(true, escenario.viewModel.falloActualizacion.value)
        assertNull(escenario.viewModel.ultimoResultado.value)
        assertEquals(EstadoPedido.RECEPCIONADO, escenario.pedidoService.buscarPorId(escenario.pedido.idPedido)?.estado)
        assertEquals(inventarioAntes, inventarioRepository.inventario.value)
    }

    @Test
    fun mensajeMostradoLimpiaElAvisoDeFallo() = runTest(dispatcher) {
        val escenario: EscenarioConFallo = crearEscenarioConFallo()
        escenario.viewModel.avanzar(escenario.pedido.idPedido)
        assertEquals(true, escenario.viewModel.falloActualizacion.value)

        escenario.viewModel.mensajeMostrado()

        assertEquals(false, escenario.viewModel.falloActualizacion.value)
    }

    /** Registra un pedido de un Pepperoni de [cliente] con [pedidoService]. */
    private fun registrarPedidoDe(pedidoService: PedidoService, cliente: Cliente): Pedido {
        val items: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = 1))
        pedidoService.registrarPedido(cliente = cliente, items = items, notas = null)
        return pedidoRepository.pedidos.value.last()
    }

    private fun ids(pedidos: List<Pedido>?): List<Int> = pedidos.orEmpty().map { pedido: Pedido -> pedido.idPedido }
}
