package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.SesionRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.service.AutenticacionService
import cl.duoc.pmy2201.pizzeria.service.ClienteService
import cl.duoc.pmy2201.pizzeria.service.ResultadoLogin
import cl.duoc.pmy2201.pizzeria.ui.CuentaRepositoryFalso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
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

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperacionViewModelTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    private val contrasena: String = "clave1234"
    private val nuevaContrasena: String = "nueva5678"
    private val correoAdministrador: String = AutenticacionService.CORREO_ADMINISTRADOR

    private val ahora: Long = 1_000_000L
    private val cuentaRepository: CuentaRepositoryFalso = CuentaRepositoryFalso()
    private val servicio: AutenticacionService = AutenticacionService(
        cuentaRepository = cuentaRepository,
        sesionRepository = SesionRepositoryEnMemoria(),
        clienteService = ClienteService(ClienteRepositoryEnMemoria()),
        reloj = { ahora }
    )

    @BeforeTest
    fun configurarDispatcherPrincipal() {
        Dispatchers.setMain(dispatcher)
    }

    @BeforeTest
    fun crearCuentaDelAdministrador() {
        servicio.configurarAdministrador(contrasena = contrasena, confirmacion = contrasena)
    }

    @AfterTest
    fun restaurarDispatcherPrincipal() {
        Dispatchers.resetMain()
    }

    private fun crearViewModel(): RecuperacionViewModel =
        RecuperacionViewModel(autenticacionService = servicio, dispatcher = dispatcher)

    private fun estadoDe(viewModel: RecuperacionViewModel): EstadoRecuperacion = assertNotNull(viewModel.estado.value)

    /** Pide un código para el administrador y retorna el que se publicó para notificar. */
    private fun TestScope.solicitarCodigoAdministrador(viewModel: RecuperacionViewModel): String {
        viewModel.cambiarCorreo(correoAdministrador)
        viewModel.solicitarCodigo()
        runCurrent()
        return assertNotNull(viewModel.codigoPorNotificar.value).codigo
    }

    /** Restablece la contraseña del administrador a [nuevaContrasena] con un código vigente. */
    private fun TestScope.restablecerConCodigoVigente(viewModel: RecuperacionViewModel) {
        val codigo: String = solicitarCodigoAdministrador(viewModel)
        viewModel.cambiarCodigo(codigo)
        viewModel.cambiarNueva(nuevaContrasena)
        viewModel.cambiarConfirmacion(nuevaContrasena)
        viewModel.restablecer()
        runCurrent()
    }

    /** Retorna un código de 6 dígitos distinto de [codigo], cambiando su último dígito. */
    private fun codigoDistintoDe(codigo: String): String {
        val ultimo: Char = codigo.last()
        val otro: Char = if (ultimo == '9') '0' else ultimo + 1
        return codigo.dropLast(1) + otro
    }

    @Test
    fun solicitarCodigoConCorreoVacioNoLlamaAlServicio() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        viewModel.cambiarCorreo("  ")

        viewModel.solicitarCodigo()

        assertFalse(estadoDe(viewModel).procesando)
        runCurrent()
        assertEquals(
            EstadoRecuperacion(correo = "  ", errores = setOf(ErrorCuenta.CORREO_INVALIDO)),
            viewModel.estado.value
        )
        assertNull(viewModel.codigoPorNotificar.value)
        assertNull(assertNotNull(cuentaRepository.buscar(correoAdministrador)).hashCodigo)
    }

    @Test
    fun solicitarCodigoConFormatoInvalidoPasaARestablecerSinPublicarCodigo() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        viewModel.cambiarCorreo("ana@")

        viewModel.solicitarCodigo()
        runCurrent()

        assertEquals(
            EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = "ana@", codigoEnviado = true),
            viewModel.estado.value
        )
        assertNull(viewModel.codigoPorNotificar.value)
    }

    @Test
    fun solicitarCodigoConCorreoExistentePublicaElCodigoYPasaARestablecer() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        viewModel.cambiarCorreo(correoAdministrador)

        viewModel.solicitarCodigo()
        runCurrent()

        val porNotificar: CodigoParaNotificar = assertNotNull(viewModel.codigoPorNotificar.value)
        assertEquals(correoAdministrador, porNotificar.correo)
        assertEquals(6, porNotificar.codigo.length)
        assertEquals(
            EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = correoAdministrador, codigoEnviado = true),
            viewModel.estado.value
        )
        assertNotNull(assertNotNull(cuentaRepository.buscar(correoAdministrador)).hashCodigo)
    }

    @Test
    fun solicitarCodigoConCorreoInexistentePasaARestablecerSinPublicarCodigo() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        viewModel.cambiarCorreo("nadie@example.com")

        viewModel.solicitarCodigo()
        runCurrent()

        assertEquals(
            EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = "nadie@example.com", codigoEnviado = true),
            viewModel.estado.value
        )
        assertNull(viewModel.codigoPorNotificar.value)
    }

    @Test
    fun codigoNotificadoLimpiaElCodigoPorNotificar() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        solicitarCodigoAdministrador(viewModel)

        viewModel.codigoNotificado()

        assertNull(viewModel.codigoPorNotificar.value)
    }

    @Test
    fun abrirConCodigoEscribeCorreoYCodigoEnRestablecer() {
        val viewModel: RecuperacionViewModel = crearViewModel()

        viewModel.abrirConCodigo(correo = correoAdministrador, codigo = "123456")

        assertEquals(
            EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = correoAdministrador, codigo = "123456"),
            viewModel.estado.value
        )
    }

    @Test
    fun restablecerConExitoPublicaYLaNuevaContrasenaSirveParaIngresar() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()

        restablecerConCodigoVigente(viewModel)

        assertEquals(true, viewModel.contrasenaRestablecida.value)
        assertEquals(EstadoRecuperacion(), viewModel.estado.value)
        assertIs<ResultadoLogin.Exitoso>(
            servicio.iniciarSesion(correo = correoAdministrador, contrasena = nuevaContrasena)
        )
    }

    @Test
    fun restablecerConCodigoIncorrectoPublicaCodigoInvalido() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        val codigo: String = solicitarCodigoAdministrador(viewModel)
        val incorrecto: String = codigoDistintoDe(codigo)
        viewModel.cambiarCodigo(incorrecto)
        viewModel.cambiarNueva(nuevaContrasena)
        viewModel.cambiarConfirmacion(nuevaContrasena)

        viewModel.restablecer()
        runCurrent()

        val estado: EstadoRecuperacion = estadoDe(viewModel)
        assertEquals(setOf(ErrorCuenta.CODIGO_INVALIDO), estado.errores)
        assertEquals(incorrecto, estado.codigo)
        assertEquals(nuevaContrasena, estado.nueva)
        assertFalse(estado.procesando)
        assertEquals(false, viewModel.contrasenaRestablecida.value)
    }

    @Test
    fun restablecimientoAtendidoVuelveAFalse() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        restablecerConCodigoVigente(viewModel)
        assertEquals(true, viewModel.contrasenaRestablecida.value)

        viewModel.restablecimientoAtendido()

        assertEquals(false, viewModel.contrasenaRestablecida.value)
    }

    @Test
    fun cambiarUnCampoQuitaSoloSusErrores() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        viewModel.solicitarCodigo()
        assertEquals(setOf(ErrorCuenta.CORREO_INVALIDO), estadoDe(viewModel).errores)

        viewModel.cambiarCorreo(correoAdministrador)
        assertEquals(emptySet(), estadoDe(viewModel).errores)

        viewModel.abrirConCodigo(correo = correoAdministrador, codigo = "123456")
        viewModel.cambiarNueva("corta")
        viewModel.cambiarConfirmacion("otra")
        viewModel.restablecer()
        runCurrent()
        assertEquals(
            setOf(ErrorCuenta.CONTRASENA_DEBIL, ErrorCuenta.CONTRASENAS_DISTINTAS, ErrorCuenta.CODIGO_INVALIDO),
            estadoDe(viewModel).errores
        )

        viewModel.cambiarCodigo("654321")
        assertEquals(
            setOf(ErrorCuenta.CONTRASENA_DEBIL, ErrorCuenta.CONTRASENAS_DISTINTAS),
            estadoDe(viewModel).errores
        )

        viewModel.cambiarNueva(nuevaContrasena)
        assertEquals(setOf(ErrorCuenta.CONTRASENAS_DISTINTAS), estadoDe(viewModel).errores)

        viewModel.cambiarConfirmacion(nuevaContrasena)
        assertEquals(emptySet(), estadoDe(viewModel).errores)
    }

    @Test
    fun enRestablecerCampoInvalidoNoMuestraErrorHastaTocarloYCorregirloLoQuita() {
        val viewModel: RecuperacionViewModel = crearViewModel()
        viewModel.abrirConCodigo(correo = correoAdministrador, codigo = "123456")

        viewModel.cambiarNueva("corta")
        assertEquals(emptySet(), estadoDe(viewModel).errores)

        viewModel.marcarTocado(CampoCuenta.CONTRASENA)
        assertEquals(setOf(ErrorCuenta.CONTRASENA_DEBIL), estadoDe(viewModel).errores)

        viewModel.cambiarNueva(nuevaContrasena)
        assertEquals(emptySet(), estadoDe(viewModel).errores)
    }

    @Test
    fun enRestablecerContrasenasDistintasSoloSeMarcanEnLaConfirmacionTocada() {
        val viewModel: RecuperacionViewModel = crearViewModel()
        viewModel.abrirConCodigo(correo = correoAdministrador, codigo = "123456")
        viewModel.cambiarNueva(nuevaContrasena)
        viewModel.cambiarConfirmacion("otra1234")

        viewModel.marcarTocado(CampoCuenta.CONTRASENA)
        assertEquals(emptySet(), estadoDe(viewModel).errores)

        viewModel.marcarTocado(CampoCuenta.CONFIRMACION)
        assertEquals(setOf(ErrorCuenta.CONTRASENAS_DISTINTAS), estadoDe(viewModel).errores)
    }

    @Test
    fun volverASolicitarConservaElCorreoYLimpiaLoDemas() = runTest(dispatcher) {
        val viewModel: RecuperacionViewModel = crearViewModel()
        viewModel.abrirConCodigo(correo = correoAdministrador, codigo = "123456")
        viewModel.cambiarNueva("corta")
        viewModel.cambiarConfirmacion("otra")
        viewModel.restablecer()
        runCurrent()

        viewModel.volverASolicitar()

        assertEquals(EstadoRecuperacion(correo = correoAdministrador), viewModel.estado.value)
    }
}
