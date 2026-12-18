package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.SesionRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.service.AutenticacionService
import cl.duoc.pmy2201.pizzeria.service.ClienteService
import cl.duoc.pmy2201.pizzeria.ui.CuentaRepositoryFalso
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
class CrearCuentaViewModelTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    private val nombre: String = "Ana Pérez"
    private val telefono: String = "+56931717552"
    private val correo: String = "ana@example.com"
    private val direccion: String = "Av. Siempre Viva 123"
    private val contrasena: String = "clave1234"

    private val ahora: Long = 1_000_000L
    private val clienteRepository: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()
    private val sesionRepository: SesionRepositoryEnMemoria = SesionRepositoryEnMemoria()
    private val servicio: AutenticacionService = AutenticacionService(
        cuentaRepository = CuentaRepositoryFalso(),
        sesionRepository = sesionRepository,
        clienteService = ClienteService(clienteRepository),
        reloj = { ahora }
    )

    @BeforeTest
    fun configurarDispatcherPrincipal() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun restaurarDispatcherPrincipal() {
        Dispatchers.resetMain()
    }

    private fun crearViewModel(): CrearCuentaViewModel =
        CrearCuentaViewModel(autenticacionService = servicio, dispatcher = dispatcher)

    private fun estadoDe(viewModel: CrearCuentaViewModel): EstadoCrearCuenta = assertNotNull(viewModel.estado.value)

    private fun escribirDatosValidos(viewModel: CrearCuentaViewModel) {
        viewModel.cambiarNombre(nombre)
        viewModel.cambiarTelefono(telefono)
        viewModel.cambiarCorreo(correo)
        viewModel.cambiarDireccion(direccion)
        viewModel.cambiarContrasena(contrasena)
        viewModel.cambiarConfirmacion(contrasena)
    }

    private fun escribirDatosInvalidos(viewModel: CrearCuentaViewModel) {
        viewModel.cambiarNombre("Ana2")
        viewModel.cambiarTelefono("123")
        viewModel.cambiarCorreo("ana")
        viewModel.cambiarDireccion("12")
        viewModel.cambiarContrasena("corta")
        viewModel.cambiarConfirmacion("otra")
    }

    @Test
    fun crearConExitoPublicaCuentaCreadaLimpiaElEstadoYDejaLaSesionIniciada() = runTest(dispatcher) {
        val viewModel: CrearCuentaViewModel = crearViewModel()
        escribirDatosValidos(viewModel)

        viewModel.crear()
        runCurrent()

        assertEquals(true, viewModel.cuentaCreada.value)
        assertEquals(EstadoCrearCuenta(), viewModel.estado.value)
        val sesion: Cuenta = assertNotNull(sesionRepository.sesion.value)
        assertEquals(correo, sesion.correo)
        assertEquals(Rol.CLIENTE, sesion.rol)
    }

    @Test
    fun crearConDatosInvalidosPublicaUnErrorPorCampoYConservaLoEscrito() = runTest(dispatcher) {
        val viewModel: CrearCuentaViewModel = crearViewModel()
        escribirDatosInvalidos(viewModel)

        viewModel.crear()
        runCurrent()

        assertEquals(
            EstadoCrearCuenta(
                nombre = "Ana2",
                telefono = "123",
                correo = "ana",
                direccion = "12",
                contrasena = "corta",
                confirmacion = "otra",
                errores = setOf(
                    ErrorCuenta.NOMBRE_INVALIDO,
                    ErrorCuenta.TELEFONO_INVALIDO,
                    ErrorCuenta.CORREO_INVALIDO,
                    ErrorCuenta.DIRECCION_INVALIDA,
                    ErrorCuenta.CONTRASENA_DEBIL,
                    ErrorCuenta.CONTRASENAS_DISTINTAS
                )
            ),
            viewModel.estado.value
        )
        assertEquals(false, viewModel.cuentaCreada.value)
        assertNull(sesionRepository.sesion.value)
    }

    @Test
    fun crearConCorreoEnUsoPublicaCorreoEnUso() = runTest(dispatcher) {
        servicio.registrarCliente(
            nombre = "Ana Soto",
            telefono = "+56922222222",
            correo = correo,
            direccion = "Los Aromos 456",
            contrasena = contrasena,
            confirmacion = contrasena
        )
        servicio.cerrarSesion()
        val viewModel: CrearCuentaViewModel = crearViewModel()
        escribirDatosValidos(viewModel)

        viewModel.crear()
        runCurrent()

        assertEquals(setOf(ErrorCuenta.CORREO_EN_USO), estadoDe(viewModel).errores)
        assertEquals(false, viewModel.cuentaCreada.value)

        viewModel.cambiarCorreo("ana.perez@example.com")

        assertEquals(emptySet(), estadoDe(viewModel).errores)
    }

    @Test
    fun cambiarUnCampoQuitaSoloSusErrores() = runTest(dispatcher) {
        val viewModel: CrearCuentaViewModel = crearViewModel()
        escribirDatosInvalidos(viewModel)
        viewModel.crear()
        runCurrent()

        viewModel.cambiarNombre(nombre)
        assertEquals(
            setOf(
                ErrorCuenta.TELEFONO_INVALIDO,
                ErrorCuenta.CORREO_INVALIDO,
                ErrorCuenta.DIRECCION_INVALIDA,
                ErrorCuenta.CONTRASENA_DEBIL,
                ErrorCuenta.CONTRASENAS_DISTINTAS
            ),
            estadoDe(viewModel).errores
        )

        viewModel.cambiarTelefono(telefono)
        assertEquals(
            setOf(
                ErrorCuenta.CORREO_INVALIDO,
                ErrorCuenta.DIRECCION_INVALIDA,
                ErrorCuenta.CONTRASENA_DEBIL,
                ErrorCuenta.CONTRASENAS_DISTINTAS
            ),
            estadoDe(viewModel).errores
        )

        // El correo ya está tocado: el nuevo valor, corporativo, muestra su error sin esperar al envío.
        viewModel.cambiarCorreo("ana@lanonna.cl")
        assertEquals(
            setOf(
                ErrorCuenta.CORREO_CORPORATIVO,
                ErrorCuenta.DIRECCION_INVALIDA,
                ErrorCuenta.CONTRASENA_DEBIL,
                ErrorCuenta.CONTRASENAS_DISTINTAS
            ),
            estadoDe(viewModel).errores
        )

        viewModel.cambiarDireccion(direccion)
        assertEquals(
            setOf(ErrorCuenta.CORREO_CORPORATIVO, ErrorCuenta.CONTRASENA_DEBIL, ErrorCuenta.CONTRASENAS_DISTINTAS),
            estadoDe(viewModel).errores
        )

        viewModel.cambiarContrasena(contrasena)
        assertEquals(
            setOf(ErrorCuenta.CORREO_CORPORATIVO, ErrorCuenta.CONTRASENAS_DISTINTAS),
            estadoDe(viewModel).errores
        )

        viewModel.cambiarConfirmacion(contrasena)
        assertEquals(setOf(ErrorCuenta.CORREO_CORPORATIVO), estadoDe(viewModel).errores)

        viewModel.crear()
        runCurrent()
        assertEquals(setOf(ErrorCuenta.CORREO_CORPORATIVO), estadoDe(viewModel).errores)

        viewModel.cambiarCorreo(correo)
        assertEquals(emptySet(), estadoDe(viewModel).errores)
    }

    @Test
    fun campoInvalidoNoMuestraErrorHastaTocarloYCorregirloLoQuita() {
        val viewModel: CrearCuentaViewModel = crearViewModel()

        viewModel.cambiarNombre("Ana2")
        assertEquals(emptySet(), estadoDe(viewModel).errores)

        viewModel.marcarTocado(CampoCuenta.NOMBRE)
        assertEquals(setOf(ErrorCuenta.NOMBRE_INVALIDO), estadoDe(viewModel).errores)

        viewModel.cambiarNombre(nombre)
        assertEquals(emptySet(), estadoDe(viewModel).errores)
    }

    @Test
    fun contrasenasDistintasSoloSeMarcanEnLaConfirmacionTocada() {
        val viewModel: CrearCuentaViewModel = crearViewModel()
        viewModel.cambiarContrasena(contrasena)
        viewModel.cambiarConfirmacion("otra1234")

        viewModel.marcarTocado(CampoCuenta.CONTRASENA)
        assertEquals(emptySet(), estadoDe(viewModel).errores)

        viewModel.marcarTocado(CampoCuenta.CONFIRMACION)
        assertEquals(setOf(ErrorCuenta.CONTRASENAS_DISTINTAS), estadoDe(viewModel).errores)
    }

    @Test
    fun correoEnUsoSeMantieneAlEditarOtroCampoYSeQuitaAlEditarElCorreo() = runTest(dispatcher) {
        servicio.registrarCliente(
            nombre = "Ana Soto",
            telefono = "+56922222222",
            correo = correo,
            direccion = "Los Aromos 456",
            contrasena = contrasena,
            confirmacion = contrasena
        )
        servicio.cerrarSesion()
        val viewModel: CrearCuentaViewModel = crearViewModel()
        escribirDatosValidos(viewModel)
        viewModel.crear()
        runCurrent()

        viewModel.cambiarNombre("Ana María Pérez")
        assertEquals(setOf(ErrorCuenta.CORREO_EN_USO), estadoDe(viewModel).errores)

        viewModel.cambiarCorreo("ana.perez@example.com")
        assertEquals(emptySet(), estadoDe(viewModel).errores)
    }

    @Test
    fun creacionAtendidaVuelveCuentaCreadaAFalse() = runTest(dispatcher) {
        val viewModel: CrearCuentaViewModel = crearViewModel()
        escribirDatosValidos(viewModel)
        viewModel.crear()
        runCurrent()
        assertEquals(true, viewModel.cuentaCreada.value)

        viewModel.creacionAtendida()

        assertEquals(false, viewModel.cuentaCreada.value)
    }

    @Test
    fun segundaLlamadaMientrasProcesaSeIgnora() = runTest(dispatcher) {
        val viewModel: CrearCuentaViewModel = crearViewModel()
        escribirDatosValidos(viewModel)

        viewModel.crear()
        assertTrue(estadoDe(viewModel).procesando)
        viewModel.crear()
        runCurrent()

        val estado: EstadoCrearCuenta = estadoDe(viewModel)
        assertFalse(estado.procesando)
        assertEquals(emptySet(), estado.errores)
        assertEquals(true, viewModel.cuentaCreada.value)
        assertEquals(1, clienteRepository.clientes.value.size)
    }
}
