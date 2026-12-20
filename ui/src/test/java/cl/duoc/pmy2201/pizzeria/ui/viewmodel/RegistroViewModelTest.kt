package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.AsignacionRepartidorService
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.ClienteService
import cl.duoc.pmy2201.pizzeria.service.GestionClientesService
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import cl.duoc.pmy2201.pizzeria.ui.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.ui.ProductoRepositoryFalso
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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val napolitana: PizzaClasica = PizzaClasica(
        nombre = "Napolitana",
        precio = 10990.0,
        ingredientes = mapOf("Masa" to 1, "Tomate" to 150)
    )

    private val solicitudValida: SolicitudPedido = SolicitudPedido(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123",
        cantidades = mapOf(pepperoni to 1),
        notas = ""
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

    private fun crearViewModel(
        inventarioRepository: InventarioRepositoryFalso = InventarioRepositoryFalso(
            mutableMapOf("Masa" to 20, "Pepperoni" to 800, "Tomate" to 1500)
        )
    ): RegistroViewModel {
        val inventarioService: InventarioService = InventarioService(inventarioRepository)
        val pedidoService: PedidoService = PedidoService(
            inventarioService = inventarioService,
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
        return RegistroViewModel(
            productoRepository = ProductoRepositoryFalso(listOf(pepperoni, napolitana)),
            inventarioService = inventarioService,
            registroPedidoService = RegistroPedidoService(
                clienteService = ClienteService(clienteRepository),
                pedidoService = pedidoService
            ),
            gestionClientesService = GestionClientesService(
                clienteRepository = clienteRepository,
                pedidoRepository = pedidoRepository
            )
        )
    }

    /** Registra en el repositorio a Ana (con correo), María (sin correo) y Bruno, en ese orden. */
    private fun registrarClientes(): List<Cliente> {
        val clientes: List<Cliente> = listOf(
            Cliente(nombre = "Ana Pérez", telefono = "+56931717552", correo = "ana@example.com", direccion = "Av. Siempre Viva 123"),
            Cliente(nombre = "María Soto", telefono = "+56922223333", correo = null, direccion = "Los Aromos 789"),
            Cliente(nombre = "Bruno Díaz", telefono = "+56944445555", correo = "bruno@example.com", direccion = "Calle Falsa 456")
        )
        clientes.forEach { cliente: Cliente -> clienteRepository.agregar(cliente) }
        return clientes
    }

    private fun nombresSugeridos(viewModel: RegistroViewModel): List<String> =
        assertNotNull(viewModel.sugerencias.value).map { cliente: Cliente -> cliente.nombre }

    /** Los `LiveData` que vienen de flujos solo emiten con un observador activo. */
    private fun <T> observar(liveData: LiveData<T>) {
        val observador: Observer<T> = Observer { _: T -> }
        liveData.observeForever(observador)
        quitarObservadores.add { liveData.removeObserver(observador) }
    }

    private fun nombresDeClientes(): List<String> =
        clienteRepository.clientes.value.map { cliente: Cliente -> cliente.nombre }

    /** Escribe en el formulario los datos del cliente de [solicitudValida]. */
    private fun llenarCliente(viewModel: RegistroViewModel) {
        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, solicitudValida.nombre)
        viewModel.cambiarDatoCliente(CampoPedido.TELEFONO, solicitudValida.telefono)
        viewModel.cambiarDatoCliente(CampoPedido.CORREO, solicitudValida.correo)
        viewModel.cambiarDatoCliente(CampoPedido.DIRECCION, solicitudValida.direccion)
    }

    private fun estado(viewModel: RegistroViewModel): EstadoFormulario = assertNotNull(viewModel.estadoFormulario.value)

    @Test
    fun validarClienteRetornaLosCamposInvalidosSinRegistrarNada() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()

        val camposInvalidos: Set<CampoPedido> = viewModel.validarCliente(
            nombre = "A",
            telefono = "123",
            correo = "correo-malo",
            direccion = "x"
        )

        assertEquals(
            setOf(CampoPedido.NOMBRE, CampoPedido.TELEFONO, CampoPedido.CORREO, CampoPedido.DIRECCION),
            camposInvalidos
        )
        assertTrue(clienteRepository.clientes.value.isEmpty())
        assertTrue(pedidoRepository.pedidos.value.isEmpty())
        assertNull(viewModel.ultimoResultado.value)
    }

    @Test
    fun pedidoValidoQuedaRegistradoConSuClienteEnLosRepositorios() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.registrarPedido(solicitudValida)

        val registrado: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(viewModel.ultimoResultado.value)
        assertEquals(listOf(registrado.pedido), pedidoRepository.pedidos.value)
        assertEquals(listOf("Ana Pérez"), nombresDeClientes())
    }

    @Test
    fun datosInvalidosNoAgreganClienteNiPedido() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.registrarPedido(solicitudValida.copy(nombre = "A", cantidades = emptyMap()))

        assertIs<ResultadoSolicitud.DatosInvalidos>(viewModel.ultimoResultado.value)
        assertTrue(clienteRepository.clientes.value.isEmpty())
        assertTrue(pedidoRepository.pedidos.value.isEmpty())
    }

    @Test
    fun clienteNuevoSinStockQuedaEnElRepositorioDeClientes() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.registrarPedido(
            solicitudValida.copy(
                nombre = "Bruno Soto",
                correo = "bruno@example.com",
                cantidades = mapOf(pepperoni to 11)
            )
        )

        assertIs<ResultadoSolicitud.SinStock>(viewModel.ultimoResultado.value)
        assertEquals(listOf("Bruno Soto"), nombresDeClientes())
        assertTrue(pedidoRepository.pedidos.value.isEmpty())
    }

    @Test
    fun pedidoQueAgotaUnIngredienteDejaSuProductoNoDisponible() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        observar(viewModel.disponibilidad)
        runCurrent()
        assertEquals(mapOf<Producto, Boolean>(pepperoni to true, napolitana to true), viewModel.disponibilidad.value)

        viewModel.registrarPedido(solicitudValida.copy(cantidades = mapOf(pepperoni to 10)))
        runCurrent()

        assertIs<ResultadoSolicitud.Registrado>(viewModel.ultimoResultado.value)
        assertEquals(mapOf<Producto, Boolean>(pepperoni to false, napolitana to true), viewModel.disponibilidad.value)
    }

    @Test
    fun continuarConDatosValidosPasaAElegirPizzas() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        llenarCliente(viewModel)

        viewModel.continuar()

        assertEquals(PasoFormulario.ELEGIR_PIZZAS, estado(viewModel).paso)
        assertTrue(estado(viewModel).camposConError.isEmpty())
    }

    @Test
    fun continuarConDatosInvalidosMarcaSusErroresYNoAvanza() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        llenarCliente(viewModel)
        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "A")
        viewModel.cambiarDatoCliente(CampoPedido.TELEFONO, "123")

        viewModel.continuar()

        assertEquals(PasoFormulario.DATOS_CLIENTE, estado(viewModel).paso)
        assertEquals(setOf(CampoPedido.NOMBRE, CampoPedido.TELEFONO), estado(viewModel).camposConError)
    }

    @Test
    fun volverADatosClienteRegresaAlPrimerPasoSinBorrarNada() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        llenarCliente(viewModel)
        viewModel.continuar()
        viewModel.cambiarCantidad(pepperoni, 2)
        viewModel.cambiarTamano(TamanoPizza.FAMILIAR)
        viewModel.cambiarNotas("Sin cebolla")
        val enPizzas: EstadoFormulario = estado(viewModel)

        viewModel.volverADatosCliente()

        assertEquals(PasoFormulario.ELEGIR_PIZZAS, enPizzas.paso)
        assertEquals(enPizzas.copy(paso = PasoFormulario.DATOS_CLIENTE), estado(viewModel))
        assertTrue(pedidoRepository.pedidos.value.isEmpty())
    }

    @Test
    fun campoInvalidoNoTieneErrorHastaTocarloYCorregirloQuitaElErrorSinContinuar() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.cambiarDatoCliente(CampoPedido.TELEFONO, "123")
        val antesDeTocar: Set<CampoPedido> = estado(viewModel).camposConError
        viewModel.marcarTocado(CampoPedido.TELEFONO)
        val alTocar: Set<CampoPedido> = estado(viewModel).camposConError
        viewModel.cambiarDatoCliente(CampoPedido.TELEFONO, solicitudValida.telefono)

        assertTrue(antesDeTocar.isEmpty())
        assertEquals(setOf(CampoPedido.TELEFONO), alTocar)
        assertTrue(estado(viewModel).camposConError.isEmpty())
        assertEquals(PasoFormulario.DATOS_CLIENTE, estado(viewModel).paso)
    }

    @Test
    fun correoVacioNuncaTieneError() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        llenarCliente(viewModel)
        viewModel.cambiarDatoCliente(CampoPedido.CORREO, "")

        viewModel.marcarTocado(CampoPedido.CORREO)
        val alTocar: Set<CampoPedido> = estado(viewModel).camposConError
        viewModel.continuar()

        assertFalse(CampoPedido.CORREO in alTocar)
        assertFalse(CampoPedido.CORREO in estado(viewModel).camposConError)
        assertEquals(PasoFormulario.ELEGIR_PIZZAS, estado(viewModel).paso)
    }

    @Test
    fun registrarUnPedidoValidoLimpiaElEstadoYVuelveADatosCliente() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        llenarCliente(viewModel)
        viewModel.continuar()
        viewModel.cambiarCantidad(pepperoni, 2)
        viewModel.cambiarNotas("Sin cebolla")

        viewModel.registrar()

        val registrado: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(viewModel.ultimoResultado.value)
        assertEquals(listOf(registrado.pedido), pedidoRepository.pedidos.value)
        assertEquals(EstadoFormulario(), estado(viewModel))
    }

    @Test
    fun cambiarTamanoActualizaElEstado() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        val inicial: TamanoPizza = estado(viewModel).tamano

        viewModel.cambiarTamano(TamanoPizza.FAMILIAR)

        assertEquals(TamanoPizza.MEDIANA, inicial)
        assertEquals(TamanoPizza.FAMILIAR, estado(viewModel).tamano)
    }

    @Test
    fun registrarConFamiliarCreaItemsFamiliar() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        llenarCliente(viewModel)
        viewModel.continuar()
        viewModel.cambiarCantidad(pepperoni, 2)
        viewModel.cambiarCantidad(napolitana, 1)
        viewModel.cambiarTamano(TamanoPizza.FAMILIAR)

        viewModel.registrar()

        val registrado: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(viewModel.ultimoResultado.value)
        assertEquals(2, registrado.pedido.items.size)
        assertTrue(registrado.pedido.items.all { item: ItemPedido -> item.tamano == TamanoPizza.FAMILIAR })
    }

    @Test
    fun registrarConExitoVuelveAMediana() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        llenarCliente(viewModel)
        viewModel.continuar()
        viewModel.cambiarCantidad(pepperoni, 1)
        viewModel.cambiarTamano(TamanoPizza.FAMILIAR)

        viewModel.registrar()

        assertIs<ResultadoSolicitud.Registrado>(viewModel.ultimoResultado.value)
        assertEquals(TamanoPizza.MEDIANA, estado(viewModel).tamano)
    }

    @Test
    fun datosInvalidosDeClienteVuelvenADatosClienteYEditarElCampoQuitaSuError() = runTest(dispatcher) {
        val viewModel: RegistroViewModel = crearViewModel()
        llenarCliente(viewModel)
        viewModel.continuar()
        viewModel.cambiarCantidad(pepperoni, 1)
        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "A")

        viewModel.registrar()
        val trasRegistrar: EstadoFormulario = estado(viewModel)
        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, solicitudValida.nombre)

        assertIs<ResultadoSolicitud.DatosInvalidos>(viewModel.ultimoResultado.value)
        assertEquals(PasoFormulario.DATOS_CLIENTE, trasRegistrar.paso)
        assertEquals(setOf(CampoPedido.NOMBRE), trasRegistrar.camposConError)
        assertTrue(estado(viewModel).camposConError.isEmpty())
        assertEquals(mapOf<Producto, Int>(pepperoni to 1), estado(viewModel).cantidades)
    }

    @Test
    fun pizzaQueSeAgotaPierdeSuCantidad() = runTest(dispatcher) {
        val inventarioRepository: InventarioRepositoryFalso = InventarioRepositoryFalso(
            mutableMapOf("Masa" to 20, "Pepperoni" to 800, "Tomate" to 1500)
        )
        val viewModel: RegistroViewModel = crearViewModel(inventarioRepository)
        runCurrent()
        viewModel.cambiarCantidad(pepperoni, 2)
        viewModel.cambiarCantidad(napolitana, 1)

        inventarioRepository.actualizar(mapOf("Pepperoni" to 50))
        runCurrent()

        assertEquals(mapOf<Producto, Int>(napolitana to 1), estado(viewModel).cantidades)
        assertEquals(1, estado(viewModel).totalPizzas)
    }

    @Test
    fun sugerenciasCoincidenPorNombreSinImportarTildes() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "Maria")

        assertEquals(listOf("María Soto"), nombresSugeridos(viewModel))
    }

    @Test
    fun sugerenciasCoincidenPorTelefono() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "9 3171")

        assertEquals(listOf("Ana Pérez"), nombresSugeridos(viewModel))
    }

    @Test
    fun sugerenciasCoincidenPorCorreo() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "bruno@")

        assertEquals(listOf("Bruno Díaz"), nombresSugeridos(viewModel))
    }

    @Test
    fun sugerenciasSeLimitanACinco() = runTest(dispatcher) {
        listOf("Ana", "Andrea", "Andrés", "Ángela", "Anita", "Antonia", "Anselmo").forEachIndexed { indice: Int, nombre: String ->
            clienteRepository.agregar(
                Cliente(nombre = nombre, telefono = "+5691111000$indice", correo = null, direccion = "Calle Uno 123")
            )
        }
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "an")

        assertEquals(5, nombresSugeridos(viewModel).size)
    }

    @Test
    fun sinSugerenciasConMenosDeDosCaracteres() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: RegistroViewModel = crearViewModel()

        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "Ma")
        val conDos: List<String> = nombresSugeridos(viewModel)
        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, " M ")

        assertEquals(listOf("María Soto"), conDos)
        assertTrue(nombresSugeridos(viewModel).isEmpty())
    }

    @Test
    fun elegirUnaSugerenciaLlenaLosCamposYOcultaLasSugerencias() = runTest(dispatcher) {
        val maria: Cliente = registrarClientes()[1]
        val viewModel: RegistroViewModel = crearViewModel()
        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "mar")

        viewModel.elegirCliente(maria)

        val estadoTrasElegir: EstadoFormulario = estado(viewModel)
        assertEquals("María Soto", estadoTrasElegir.nombre)
        assertEquals("+56922223333", estadoTrasElegir.telefono)
        assertEquals("", estadoTrasElegir.correo)
        assertEquals("Los Aromos 789", estadoTrasElegir.direccion)
        assertTrue(estadoTrasElegir.camposConError.isEmpty())
        assertTrue(nombresSugeridos(viewModel).isEmpty())
    }

    @Test
    fun registrarConElClienteElegidoNoLoDuplica() = runTest(dispatcher) {
        val ana: Cliente = registrarClientes()[0]
        val viewModel: RegistroViewModel = crearViewModel()
        viewModel.cambiarDatoCliente(CampoPedido.NOMBRE, "ana")
        viewModel.elegirCliente(ana)
        viewModel.cambiarDatoCliente(CampoPedido.DIRECCION, "Pasaje Dos 456")
        viewModel.continuar()
        viewModel.cambiarCantidad(pepperoni, 1)

        viewModel.registrar()

        val registrado: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(viewModel.ultimoResultado.value)
        assertEquals(listOf("Ana Pérez", "María Soto", "Bruno Díaz"), nombresDeClientes())
        assertEquals(ana, registrado.pedido.cliente)
        assertEquals("Pasaje Dos 456", registrado.pedido.direccionEntrega)
    }
}
