package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.service.CampoCliente
import cl.duoc.pmy2201.pizzeria.service.FiltroClientes
import cl.duoc.pmy2201.pizzeria.service.GestionClientesService
import cl.duoc.pmy2201.pizzeria.service.OrdenClientes
import cl.duoc.pmy2201.pizzeria.service.PedidoService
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClientesViewModelTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val pedro: Cliente = Cliente(
        nombre = "Pedro Soto",
        telefono = "+56987654321",
        correo = "pedro@example.com",
        direccion = "Calle Falsa 456"
    )

    private val ana: Cliente = Cliente(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123",
        preferencias = "Sin cebolla"
    )

    private val luis: Cliente = Cliente(
        nombre = "Luis Rojas",
        telefono = "+56911112222",
        correo = null,
        direccion = "Los Aromos 789"
    )

    private val clienteRepository: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()

    private val pedidoRepository: PedidoRepositoryEnMemoria =
        PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)

    private var siguienteIdPedido: Int = 1

    @BeforeTest
    fun configurarDispatcherPrincipal() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun restaurarDispatcherPrincipal() {
        Dispatchers.resetMain()
    }

    private fun crearViewModel(): ClientesViewModel = ClientesViewModel(
        gestionClientesService = GestionClientesService(
            clienteRepository = clienteRepository,
            pedidoRepository = pedidoRepository
        ),
        clienteRepository = clienteRepository,
        pedidoRepository = pedidoRepository
    )

    /** Registra en el repositorio a Pedro, Ana y Luis, en ese orden. */
    private fun registrarClientes() {
        clienteRepository.agregar(pedro)
        clienteRepository.agregar(ana)
        clienteRepository.agregar(luis)
    }

    /** Agrega al repositorio un pedido de [cliente] en el [estado] indicado. */
    private fun agregarPedido(cliente: Cliente, estado: EstadoPedido = EstadoPedido.ENTREGADO) {
        pedidoRepository.agregar(
            Pedido(
                idPedido = siguienteIdPedido++,
                cliente = cliente,
                items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
                notas = null,
                estado = estado
            )
        )
    }

    /** Escribe en el formulario los datos de un cliente nuevo válido. */
    private fun llenarFormulario(viewModel: ClientesViewModel) {
        viewModel.cambiarCampo(CampoCliente.NOMBRE, "Marta Díaz")
        viewModel.cambiarCampo(CampoCliente.TELEFONO, "9 4444 5555")
        viewModel.cambiarCampo(CampoCliente.CORREO, "marta@example.com")
        viewModel.cambiarCampo(CampoCliente.DIRECCION, "Pasaje Uno 321")
        viewModel.cambiarPreferencias("Masa delgada")
    }

    private fun estado(viewModel: ClientesViewModel): EstadoClientes = assertNotNull(viewModel.estado.value)

    private fun nombres(viewModel: ClientesViewModel): List<String> =
        estado(viewModel).clientes.map { enVista: ClienteEnVista -> enVista.cliente.nombre }

    @Test
    fun listaInicialMuestraLosClientesDelRepositorioConSuFrecuencia() = runTest(dispatcher) {
        registrarClientes()
        agregarPedido(ana)
        agregarPedido(ana)
        agregarPedido(pedro)

        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        assertEquals(
            listOf(
                ClienteEnVista(cliente = ana, frecuente = true),
                ClienteEnVista(cliente = luis, frecuente = false),
                ClienteEnVista(cliente = pedro, frecuente = false)
            ),
            estado(viewModel).clientes
        )
        assertFalse(estado(viewModel).formularioAbierto)
    }

    @Test
    fun busquedaFiltraPorNombreOTelefono() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.cambiarBusqueda("pérez")
        assertEquals(listOf("Ana Pérez"), nombres(viewModel))

        viewModel.cambiarBusqueda("8765")
        assertEquals(listOf("Pedro Soto"), nombres(viewModel))

        viewModel.cambiarBusqueda("")
        assertEquals(listOf("Ana Pérez", "Luis Rojas", "Pedro Soto"), nombres(viewModel))
    }

    @Test
    fun filtroFrecuentesMuestraSoloLosClientesConMasDeUnPedido() = runTest(dispatcher) {
        registrarClientes()
        agregarPedido(ana)
        agregarPedido(ana)
        agregarPedido(pedro)
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.cambiarFiltro(FiltroClientes.FRECUENTES)

        assertEquals(FiltroClientes.FRECUENTES, estado(viewModel).filtro)
        assertEquals(listOf("Ana Pérez"), nombres(viewModel))
    }

    @Test
    fun ordenNombreEsAlfabeticoYRecientesMuestraPrimeroElUltimoRegistrado() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        assertEquals(OrdenClientes.NOMBRE, estado(viewModel).orden)
        assertEquals(listOf("Ana Pérez", "Luis Rojas", "Pedro Soto"), nombres(viewModel))

        viewModel.cambiarOrden(OrdenClientes.RECIENTES)

        assertEquals(listOf("Luis Rojas", "Ana Pérez", "Pedro Soto"), nombres(viewModel))
    }

    @Test
    fun agregarUnPedidoActualizaLaListaYMarcaAlClienteFrecuente() = runTest(dispatcher) {
        registrarClientes()
        agregarPedido(ana)
        val viewModel: ClientesViewModel = crearViewModel()
        viewModel.cambiarFiltro(FiltroClientes.FRECUENTES)
        runCurrent()
        assertTrue(estado(viewModel).clientes.isEmpty())

        agregarPedido(ana)
        runCurrent()

        assertEquals(listOf(ClienteEnVista(cliente = ana, frecuente = true)), estado(viewModel).clientes)
    }

    @Test
    fun clientesAgregadosAlRepositorioDespuesDeCrearloAparecenEnLaLista() = runTest(dispatcher) {
        val viewModel: ClientesViewModel = crearViewModel()
        viewModel.cambiarOrden(OrdenClientes.RECIENTES)
        runCurrent()
        assertTrue(estado(viewModel).clientes.isEmpty())

        clienteRepository.agregar(pedro)
        clienteRepository.agregar(ana)
        runCurrent()

        assertEquals(listOf("Ana Pérez", "Pedro Soto"), nombres(viewModel))
    }

    @Test
    fun guardarClienteNuevoValidoCierraElFormularioConAvisoGuardadoYApareceEnLaLista() = runTest(dispatcher) {
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.nuevoCliente()
        assertTrue(estado(viewModel).formularioAbierto)
        assertNull(estado(viewModel).editando)
        llenarFormulario(viewModel)
        viewModel.guardar()
        runCurrent()

        val actual: EstadoClientes = estado(viewModel)
        assertFalse(actual.formularioAbierto)
        assertEquals("", actual.nombre)
        assertEquals(emptySet(), actual.camposConError)
        assertEquals(AvisoClientes.Guardado, actual.aviso)
        assertEquals(listOf("Marta Díaz"), nombres(viewModel))
        val guardada: Cliente = clienteRepository.clientes.value.single()
        assertEquals("+56944445555", guardada.telefono)
        assertEquals("Masa delgada", guardada.preferencias)
    }

    @Test
    fun campoInvalidoMuestraErrorSoloAlTocarloYSeQuitaAlCorregirlo() = runTest(dispatcher) {
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()
        viewModel.nuevoCliente()

        viewModel.cambiarCampo(CampoCliente.NOMBRE, "A")
        assertEquals(emptySet(), estado(viewModel).camposConError)

        viewModel.marcarTocado(CampoCliente.NOMBRE)
        assertEquals(setOf(CampoCliente.NOMBRE), estado(viewModel).camposConError)

        viewModel.cambiarCampo(CampoCliente.NOMBRE, "Ana Pérez")
        assertEquals(emptySet(), estado(viewModel).camposConError)
    }

    @Test
    fun guardarConDatosInvalidosMarcaTodosLosCamposInvalidosYNoCierraElFormulario() = runTest(dispatcher) {
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()
        viewModel.nuevoCliente()
        viewModel.cambiarCampo(CampoCliente.NOMBRE, "A")
        viewModel.cambiarCampo(CampoCliente.CORREO, "correo-malo")

        viewModel.guardar()
        runCurrent()

        val actual: EstadoClientes = estado(viewModel)
        assertEquals(
            setOf(CampoCliente.NOMBRE, CampoCliente.TELEFONO, CampoCliente.CORREO, CampoCliente.DIRECCION),
            actual.camposConError
        )
        assertTrue(actual.formularioAbierto)
        assertEquals("A", actual.nombre)
        assertNull(actual.aviso)
        assertTrue(clienteRepository.clientes.value.isEmpty())
    }

    @Test
    fun guardarClienteDuplicadoMuestraAvisoDuplicadoYMantieneElFormulario() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()
        viewModel.nuevoCliente()
        viewModel.cambiarCampo(CampoCliente.NOMBRE, "ana pérez")
        viewModel.cambiarCampo(CampoCliente.TELEFONO, "+56900000000")
        viewModel.cambiarCampo(CampoCliente.CORREO, "ANA@example.com")
        viewModel.cambiarCampo(CampoCliente.DIRECCION, "Otra Calle 100")

        viewModel.guardar()
        runCurrent()

        val actual: EstadoClientes = estado(viewModel)
        assertEquals(AvisoClientes.Duplicado, actual.aviso)
        assertTrue(actual.formularioAbierto)
        assertEquals("ana pérez", actual.nombre)
        assertEquals(3, clienteRepository.clientes.value.size)
    }

    @Test
    fun editarAbreElFormularioConSusDatosYConservaElCorreo() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.editar(ana)

        val abierto: EstadoClientes = estado(viewModel)
        assertTrue(abierto.formularioAbierto)
        assertEquals(ana, abierto.editando)
        assertEquals("Ana Pérez", abierto.nombre)
        assertEquals("+56931717552", abierto.telefono)
        assertEquals("ana@example.com", abierto.correo)
        assertEquals("Av. Siempre Viva 123", abierto.direccion)
        assertEquals("Sin cebolla", abierto.preferencias)

        viewModel.cambiarCampo(CampoCliente.CORREO, "otro@example.com")
        assertEquals("ana@example.com", estado(viewModel).correo)

        viewModel.cambiarCampo(CampoCliente.DIRECCION, "Nueva Dirección 999")
        viewModel.guardar()
        runCurrent()

        assertEquals(AvisoClientes.Guardado, estado(viewModel).aviso)
        assertFalse(estado(viewModel).formularioAbierto)
        val editada: Cliente = clienteRepository.clientes.value[1]
        assertEquals("ana@example.com", editada.correo)
        assertEquals("Nueva Dirección 999", editada.direccion)
        assertEquals(
            "Nueva Dirección 999",
            estado(viewModel).clientes.first { enVista: ClienteEnVista -> enVista.cliente == ana }.cliente.direccion
        )
    }

    @Test
    fun editarClienteSinCorreoPermiteEscribirleUnCorreoYGuardarlo() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.editar(luis)
        assertTrue(estado(viewModel).correoEditable)
        assertEquals("", estado(viewModel).correo)

        viewModel.cambiarCampo(CampoCliente.CORREO, "luis@example.com")
        assertEquals("luis@example.com", estado(viewModel).correo)
        viewModel.guardar()
        runCurrent()

        assertEquals(AvisoClientes.Guardado, estado(viewModel).aviso)
        assertFalse(estado(viewModel).formularioAbierto)
        val editado: Cliente = clienteRepository.clientes.value[2]
        assertEquals("Luis Rojas", editado.nombre)
        assertEquals("luis@example.com", editado.correo)
    }

    @Test
    fun correoEditableAlCrearYBloqueadoAlEditarUnClienteConCorreo() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.nuevoCliente()
        assertTrue(estado(viewModel).correoEditable)
        viewModel.cambiarCampo(CampoCliente.CORREO, "marta@example.com")
        assertEquals("marta@example.com", estado(viewModel).correo)

        viewModel.editar(pedro)
        assertFalse(estado(viewModel).correoEditable)
        viewModel.cambiarCampo(CampoCliente.CORREO, "otro@example.com")
        assertEquals("pedro@example.com", estado(viewModel).correo)
    }

    @Test
    fun confirmarEliminarQuitaAlClienteConAvisoEliminado() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.pedirEliminar(pedro)
        assertEquals(pedro, estado(viewModel).clienteAEliminar)
        viewModel.confirmarEliminar()
        runCurrent()

        assertEquals(AvisoClientes.Eliminado, estado(viewModel).aviso)
        assertNull(estado(viewModel).clienteAEliminar)
        assertEquals(listOf("Ana Pérez", "Luis Rojas"), nombres(viewModel))
    }

    @Test
    fun cancelarEliminarNoEliminaAlCliente() = runTest(dispatcher) {
        registrarClientes()
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.pedirEliminar(pedro)
        viewModel.cancelarEliminar()
        viewModel.confirmarEliminar()
        runCurrent()

        assertNull(estado(viewModel).clienteAEliminar)
        assertNull(estado(viewModel).aviso)
        assertEquals(3, clienteRepository.clientes.value.size)
    }

    @Test
    fun eliminarClienteConPedidosEnCursoMuestraAvisoYLoConserva() = runTest(dispatcher) {
        registrarClientes()
        agregarPedido(ana, estado = EstadoPedido.EN_PREPARACION)
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()

        viewModel.pedirEliminar(ana)
        viewModel.confirmarEliminar()
        runCurrent()

        assertEquals(AvisoClientes.ConPedidosEnCurso, estado(viewModel).aviso)
        assertNull(estado(viewModel).clienteAEliminar)
        assertTrue(ana in clienteRepository.clientes.value)
        assertEquals(listOf("Ana Pérez", "Luis Rojas", "Pedro Soto"), nombres(viewModel))
    }

    @Test
    fun cancelarFormularioCierraYLimpiaLosDatos() = runTest(dispatcher) {
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()
        viewModel.nuevoCliente()
        viewModel.cambiarCampo(CampoCliente.NOMBRE, "A")
        viewModel.marcarTocado(CampoCliente.NOMBRE)

        viewModel.cancelarFormulario()

        val actual: EstadoClientes = estado(viewModel)
        assertFalse(actual.formularioAbierto)
        assertEquals("", actual.nombre)
        assertEquals(emptySet(), actual.camposConError)
        assertTrue(clienteRepository.clientes.value.isEmpty())

        viewModel.nuevoCliente()
        assertEquals(emptySet(), estado(viewModel).camposConError)
    }

    @Test
    fun avisoMostradoLimpiaElAviso() = runTest(dispatcher) {
        val viewModel: ClientesViewModel = crearViewModel()
        runCurrent()
        viewModel.nuevoCliente()
        llenarFormulario(viewModel)
        viewModel.guardar()
        assertEquals(AvisoClientes.Guardado, estado(viewModel).aviso)

        viewModel.avisoMostrado()

        assertNull(estado(viewModel).aviso)
    }
}
