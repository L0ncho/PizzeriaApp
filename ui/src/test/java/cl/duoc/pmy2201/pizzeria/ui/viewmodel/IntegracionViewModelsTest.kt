package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.data.SesionRepository
import cl.duoc.pmy2201.pizzeria.data.SesionRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.service.AsignacionRepartidorService
import cl.duoc.pmy2201.pizzeria.service.CampoCliente
import cl.duoc.pmy2201.pizzeria.service.CargaDatosService
import cl.duoc.pmy2201.pizzeria.service.ClienteService
import cl.duoc.pmy2201.pizzeria.service.GestionClientesService
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import cl.duoc.pmy2201.pizzeria.ui.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.ui.ProductoRepositoryFalso
import cl.duoc.pmy2201.pizzeria.ui.RepartidorRepositoryFalso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Pruebas de integración: los ViewModels comparten los mismos repositorios y servicios, armados igual
 * que en el contenedor de la app, para comprobar que un cambio hecho desde uno se refleja en los otros.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IntegracionViewModelsTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    private val duracionEtapa: Long = 1000L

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

    /** Quita los observadores registrados con [observar]; se ejecutan al terminar cada prueba. */
    private val quitarObservadores: MutableList<() -> Unit> = mutableListOf()

    /** Repositorios y servicios compartidos, armados igual que en el contenedor de la app. */
    private class Grafo(
        val productoRepository: ProductoRepository,
        val inventarioRepository: InventarioRepository,
        val repartidorRepository: RepartidorRepository,
        val clienteRepository: ClienteRepository,
        val pedidoRepository: PedidoRepository,
        val sesionRepository: SesionRepository,
        val cargaDatosService: CargaDatosService,
        val inventarioService: InventarioService,
        val pedidoService: PedidoService,
        val registroPedidoService: RegistroPedidoService,
        val gestionClientesService: GestionClientesService
    )

    /** Los ViewModels de la app, creados sobre el mismo [Grafo]. */
    private class App(
        val main: MainViewModel,
        val registro: RegistroViewModel,
        val consulta: ConsultaViewModel,
        val pedidos: PedidosViewModel,
        val clientes: ClientesViewModel
    )

    @BeforeTest
    fun configurarDispatcherPrincipal() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun restaurarDispatcherPrincipal() {
        quitarObservadores.forEach { quitar: () -> Unit -> quitar() }
        Dispatchers.resetMain()
    }

    private fun crearGrafo(
        existencias: MutableMap<String, Int> = mutableMapOf("Masa" to 20, "Pepperoni" to 800, "Tomate" to 1500)
    ): Grafo {
        val inventarioRepository: InventarioRepository = InventarioRepositoryFalso(existencias)
        val repartidorRepository: RepartidorRepository = RepartidorRepositoryFalso(
            listOf(
                Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = true, distanciaKm = 3.5)
            )
        )
        val clienteRepository: ClienteRepository = ClienteRepositoryEnMemoria()
        val pedidoRepository: PedidoRepository =
            PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)
        val inventarioService: InventarioService = InventarioService(inventarioRepository)
        val pedidoService: PedidoService = PedidoService(
            inventarioService = inventarioService,
            asignacionRepartidorService = AsignacionRepartidorService(repartidorRepository),
            pedidoRepository = pedidoRepository,
            reloj = { 0L }
        )
        val productoRepository: ProductoRepository =
            ProductoRepositoryFalso(listOf(pepperoni, napolitana), vacioHastaCargar = true)
        return Grafo(
            productoRepository = productoRepository,
            inventarioRepository = inventarioRepository,
            repartidorRepository = repartidorRepository,
            clienteRepository = clienteRepository,
            pedidoRepository = pedidoRepository,
            sesionRepository = SesionRepositoryEnMemoria(),
            cargaDatosService = CargaDatosService(
                productoRepository = productoRepository,
                inventarioRepository = inventarioRepository,
                repartidorRepository = repartidorRepository
            ),
            inventarioService = inventarioService,
            pedidoService = pedidoService,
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

    private fun crearMain(grafo: Grafo): MainViewModel = MainViewModel(
        cargaDatosService = grafo.cargaDatosService,
        clienteRepository = grafo.clienteRepository,
        pedidoRepository = grafo.pedidoRepository,
        registroPedidoService = grafo.registroPedidoService,
        dispatcherCarga = dispatcher,
        duracionMinimaEtapaMillis = duracionEtapa
    )

    private fun crearRegistro(grafo: Grafo): RegistroViewModel = RegistroViewModel(
        productoRepository = grafo.productoRepository,
        inventarioService = grafo.inventarioService,
        registroPedidoService = grafo.registroPedidoService,
        gestionClientesService = grafo.gestionClientesService
    )

    private fun crearConsulta(grafo: Grafo): ConsultaViewModel = ConsultaViewModel(
        productoRepository = grafo.productoRepository,
        pedidoRepository = grafo.pedidoRepository,
        repartidorRepository = grafo.repartidorRepository,
        inventarioService = grafo.inventarioService,
        pedidoService = grafo.pedidoService
    )

    private fun crearPedidos(grafo: Grafo): PedidosViewModel = PedidosViewModel(
        pedidoRepository = grafo.pedidoRepository,
        repartidorRepository = grafo.repartidorRepository,
        pedidoService = grafo.pedidoService
    )

    private fun crearClientes(grafo: Grafo): ClientesViewModel = ClientesViewModel(
        gestionClientesService = grafo.gestionClientesService,
        clienteRepository = grafo.clienteRepository,
        pedidoRepository = grafo.pedidoRepository
    )

    private fun crearMisPedidos(grafo: Grafo): MisPedidosViewModel = MisPedidosViewModel(
        pedidoService = grafo.pedidoService,
        pedidoRepository = grafo.pedidoRepository,
        sesionRepository = grafo.sesionRepository
    )

    /** Crea los ViewModels sobre un grafo nuevo y observa todos sus datos; la carga queda en curso. */
    private fun crearApp(grafo: Grafo = crearGrafo()): App {
        val app: App = App(
            main = crearMain(grafo),
            registro = crearRegistro(grafo),
            consulta = crearConsulta(grafo),
            pedidos = crearPedidos(grafo),
            clientes = crearClientes(grafo)
        )
        observar(app.main.resumen)
        observar(app.registro.productos)
        observar(app.registro.disponibilidad)
        observar(app.consulta.productos)
        observar(app.consulta.disponibilidad)
        observar(app.consulta.repartidores)
        observar(app.pedidos.pedidos)
        observar(app.pedidos.hayRepartidorDisponible)
        observar(app.clientes.estado)
        return app
    }

    /** Los `LiveData` que vienen de flujos solo emiten con un observador activo. */
    private fun <T> observar(liveData: LiveData<T>) {
        val observador: Observer<T> = Observer { _: T -> }
        liveData.observeForever(observador)
        quitarObservadores.add { liveData.removeObserver(observador) }
    }

    private fun nombresDeClientes(app: App): List<String>? =
        app.clientes.estado.value?.clientes?.map { enVista: ClienteEnVista -> enVista.cliente.nombre }

    @Test
    fun cargaDeMainDejaLaCartaYLaDisponibilidadEnConsultaYRegistro() = runTest(dispatcher) {
        val grafo: Grafo = crearGrafo()
        val registro: RegistroViewModel = crearRegistro(grafo)
        val consulta: ConsultaViewModel = crearConsulta(grafo)
        observar(registro.productos)
        observar(registro.disponibilidad)
        observar(consulta.productos)
        observar(consulta.disponibilidad)
        runCurrent()

        assertEquals(emptyList<Producto>(), consulta.productos.value)
        assertEquals(emptyList<Producto>(), registro.productos.value)
        assertEquals(emptyMap<Producto, Boolean>(), consulta.disponibilidad.value)
        assertEquals(emptyMap<Producto, Boolean>(), registro.disponibilidad.value)

        val main: MainViewModel = crearMain(grafo)
        advanceUntilIdle()

        val carta: List<Producto> = listOf(pepperoni, napolitana)
        val disponibilidadEsperada: Map<Producto, Boolean> = mapOf(pepperoni to true, napolitana to true)
        assertEquals(EtapaCarga.LISTA, main.etapaCarga.value)
        assertEquals(carta, consulta.productos.value)
        assertEquals(carta, registro.productos.value)
        assertEquals(disponibilidadEsperada, consulta.disponibilidad.value)
        assertEquals(disponibilidadEsperada, registro.disponibilidad.value)
    }

    @Test
    fun pedidoRegistradoSeReflejaEnMainPedidosClientesYConsulta() = runTest(dispatcher) {
        val app: App = crearApp()
        advanceUntilIdle()

        app.registro.registrarPedido(solicitudValida.copy(cantidades = mapOf(pepperoni to 10)))
        runCurrent()

        val registrado: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(app.registro.ultimoResultado.value)
        assertEquals(
            ResumenDia(totalClientes = 1, totalPedidos = 1, nombreUltimoCliente = "Ana Pérez"),
            app.main.resumen.value
        )
        assertEquals(listOf(registrado.pedido), app.pedidos.pedidos.value)
        assertEquals(listOf("Ana Pérez"), nombresDeClientes(app))
        assertEquals(
            mapOf<Producto, Boolean>(pepperoni to false, napolitana to true),
            app.consulta.disponibilidad.value
        )
    }

    @Test
    fun pedidoRegistradoApareceEnPedidosYAlCancelarloVuelveLaDisponibilidad() = runTest(dispatcher) {
        val app: App = crearApp()
        advanceUntilIdle()
        val disponibilidadAntes: Map<Producto, Boolean>? = app.registro.disponibilidad.value

        app.registro.registrarPedido(solicitudValida.copy(cantidades = mapOf(pepperoni to 10)))
        runCurrent()

        val registrado: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(app.registro.ultimoResultado.value)
        assertEquals(listOf(registrado.pedido), app.pedidos.pedidos.value)
        assertEquals(
            mapOf<Producto, Boolean>(pepperoni to false, napolitana to true),
            app.registro.disponibilidad.value
        )

        app.pedidos.cancelar(registrado.pedido.idPedido)
        runCurrent()

        assertIs<ResultadoCambioEstado.Actualizado>(app.pedidos.ultimoResultado.value)
        assertEquals(EstadoPedido.CANCELADO_EN_RECEPCION, app.pedidos.pedidos.value?.single()?.estado)
        assertEquals(disponibilidadAntes, app.registro.disponibilidad.value)
    }

    @Test
    fun enviarARepartoDesdePedidosMuestraAlRepartidorEnRepartoEnConsulta() = runTest(dispatcher) {
        val app: App = crearApp()
        advanceUntilIdle()
        app.registro.registrarPedido(solicitudValida)
        val idPedido: Int =
            assertIs<ResultadoSolicitud.Registrado>(app.registro.ultimoResultado.value).pedido.idPedido
        app.pedidos.avanzar(idPedido)

        app.pedidos.avanzar(idPedido)
        runCurrent()

        assertIs<ResultadoCambioEstado.Actualizado>(app.pedidos.ultimoResultado.value)
        val enVista: RepartidorEnVista? = app.consulta.repartidores.value?.single()
        assertEquals(1, enVista?.repartidor?.id)
        assertEquals(false, enVista?.repartidor?.disponible)
        assertEquals(idPedido, enVista?.idPedidoEnReparto)
    }

    @Test
    fun segundoPedidoDelMismoClienteLoDejaComoFrecuente() = runTest(dispatcher) {
        val app: App = crearApp()
        advanceUntilIdle()

        app.registro.registrarPedido(solicitudValida)
        val primero: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(app.registro.ultimoResultado.value)
        app.registro.registrarPedido(solicitudValida)
        val segundo: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(app.registro.ultimoResultado.value)
        runCurrent()

        assertFalse(primero.clienteRecurrente)
        assertTrue(segundo.clienteRecurrente)
        assertEquals(
            ResumenDia(totalClientes = 1, totalPedidos = 2, nombreUltimoCliente = "Ana Pérez"),
            app.main.resumen.value
        )
        assertEquals(listOf(primero.pedido, segundo.pedido), app.pedidos.pedidos.value)
        assertEquals(listOf("Ana Pérez"), nombresDeClientes(app))
        assertEquals(true, app.clientes.estado.value?.clientes?.single()?.frecuente)
    }

    @Test
    fun clienteNuevoSinStockApareceEnClientesYEnElResumenSinPedido() = runTest(dispatcher) {
        val app: App = crearApp()
        advanceUntilIdle()

        app.registro.registrarPedido(
            solicitudValida.copy(
                nombre = "Bruno Soto",
                correo = "bruno@example.com",
                cantidades = mapOf(pepperoni to 11)
            )
        )
        runCurrent()

        val sinStock: ResultadoSolicitud.SinStock =
            assertIs<ResultadoSolicitud.SinStock>(app.registro.ultimoResultado.value)
        assertTrue(sinStock.clienteAgregado)
        assertEquals(
            ResumenDia(totalClientes = 1, totalPedidos = 0, nombreUltimoCliente = "Bruno Soto"),
            app.main.resumen.value
        )
        assertEquals(listOf("Bruno Soto"), nombresDeClientes(app))
        assertEquals(emptyList<Pedido>(), app.pedidos.pedidos.value)
    }

    @Test
    fun datosInvalidosNoCambianNadaEnMainNiEnConsulta() = runTest(dispatcher) {
        val app: App = crearApp()
        advanceUntilIdle()
        val resumenAntes: ResumenDia? = app.main.resumen.value
        val pedidosAntes: List<Pedido>? = app.pedidos.pedidos.value
        val clientesAntes: List<ClienteEnVista>? = app.clientes.estado.value?.clientes
        val disponibilidadAntes: Map<Producto, Boolean>? = app.consulta.disponibilidad.value

        app.registro.registrarPedido(solicitudValida.copy(nombre = "A", cantidades = emptyMap()))
        runCurrent()

        assertIs<ResultadoSolicitud.DatosInvalidos>(app.registro.ultimoResultado.value)
        assertEquals(resumenAntes, app.main.resumen.value)
        assertEquals(pedidosAntes, app.pedidos.pedidos.value)
        assertEquals(clientesAntes, app.clientes.estado.value?.clientes)
        assertEquals(disponibilidadAntes, app.consulta.disponibilidad.value)
    }

    @Test
    fun alLlegarALaCapacidadDelDiaElSiguienteRegistroEsSinCapacidad() = runTest(dispatcher) {
        val app: App = crearApp(
            crearGrafo(existencias = mutableMapOf("Masa" to 1000, "Pepperoni" to 10000, "Tomate" to 1500))
        )
        advanceUntilIdle()

        repeat(PedidoService.CAPACIDAD_PEDIDOS_DIA) {
            app.registro.registrarPedido(solicitudValida)
            assertIs<ResultadoSolicitud.Registrado>(app.registro.ultimoResultado.value)
        }
        runCurrent()
        val resumenEnCapacidad: ResumenDia = ResumenDia(
            totalClientes = 1,
            totalPedidos = PedidoService.CAPACIDAD_PEDIDOS_DIA,
            nombreUltimoCliente = "Ana Pérez"
        )
        assertEquals(resumenEnCapacidad, app.main.resumen.value)

        app.registro.registrarPedido(solicitudValida)
        runCurrent()

        assertEquals(ResultadoSolicitud.SinCapacidad(clienteAgregado = false), app.registro.ultimoResultado.value)
        assertEquals(resumenEnCapacidad, app.main.resumen.value)
        assertEquals(PedidoService.CAPACIDAD_PEDIDOS_DIA, app.pedidos.pedidos.value?.size)
    }

    @Test
    fun clienteCreadoEnClientesYUsadoEnUnPedidoNoQuedaDuplicado() = runTest(dispatcher) {
        val grafo: Grafo = crearGrafo()
        val app: App = crearApp(grafo)
        advanceUntilIdle()
        app.clientes.nuevoCliente()
        app.clientes.cambiarCampo(CampoCliente.NOMBRE, solicitudValida.nombre)
        app.clientes.cambiarCampo(CampoCliente.TELEFONO, solicitudValida.telefono)
        app.clientes.cambiarCampo(CampoCliente.CORREO, solicitudValida.correo)
        app.clientes.cambiarCampo(CampoCliente.DIRECCION, solicitudValida.direccion)
        app.clientes.guardar()
        runCurrent()
        assertEquals(AvisoClientes.Guardado, app.clientes.estado.value?.aviso)
        assertEquals(listOf("Ana Pérez"), nombresDeClientes(app))

        app.registro.registrarPedido(solicitudValida)
        runCurrent()

        val registrado: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(app.registro.ultimoResultado.value)
        assertEquals(listOf("Ana Pérez"), nombresDeClientes(app))
        assertEquals(1, grafo.clienteRepository.clientes.value.size)
        assertEquals(listOf(registrado.pedido), app.pedidos.pedidos.value)
    }

    @Test
    fun pedidoConElCorreoDeLaSesionApareceEnMisPedidos() = runTest(dispatcher) {
        val grafo: Grafo = crearGrafo()
        val app: App = crearApp(grafo)
        grafo.sesionRepository.iniciar(
            Cuenta(correo = solicitudValida.correo, rol = Rol.CLIENTE, sal = "", hash = "")
        )
        val misPedidos: MisPedidosViewModel = crearMisPedidos(grafo)
        observar(misPedidos.enCurso)
        observar(misPedidos.anteriores)
        advanceUntilIdle()
        assertTrue(misPedidos.enCurso.value.orEmpty().isEmpty())

        app.registro.registrarPedido(solicitudValida)
        runCurrent()

        val registrado: ResultadoSolicitud.Registrado =
            assertIs<ResultadoSolicitud.Registrado>(app.registro.ultimoResultado.value)
        assertEquals(listOf(registrado.pedido), misPedidos.enCurso.value)
        assertTrue(misPedidos.anteriores.value.orEmpty().isEmpty())
    }
}
