package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.SesionRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.service.AutenticacionService
import cl.duoc.pmy2201.pizzeria.service.CampoLogin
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
class LoginViewModelTest {

    @get:Rule
    val instantTaskExecutorRule: InstantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    private val contrasena: String = "clave1234"
    private val incorrecta: String = "incorrecta1"
    private val correoAdministrador: String = AutenticacionService.CORREO_ADMINISTRADOR

    private var ahora: Long = 1_000_000L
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

    @AfterTest
    fun restaurarDispatcherPrincipal() {
        Dispatchers.resetMain()
    }

    private fun crearViewModel(): LoginViewModel = LoginViewModel(autenticacionService = servicio, dispatcher = dispatcher)

    private fun configurarAdministrador() {
        servicio.configurarAdministrador(contrasena = contrasena, confirmacion = contrasena)
    }

    private fun estadoDe(viewModel: LoginViewModel): EstadoLogin = assertNotNull(viewModel.estado.value)

    @Test
    fun modoInicialEsConfiguracionInicialSiNoHayAdministrador() {
        val viewModel: LoginViewModel = crearViewModel()

        assertEquals(EstadoLogin(modo = ModoLogin.CONFIGURACION_INICIAL), viewModel.estado.value)
    }

    @Test
    fun modoInicialEsIngresoSiYaHayAdministrador() {
        configurarAdministrador()

        val viewModel: LoginViewModel = crearViewModel()

        assertEquals(EstadoLogin(modo = ModoLogin.INGRESO), viewModel.estado.value)
    }

    @Test
    fun configurarConExitoPasaAIngresoConCorreoDelAdministradorYAviso() = runTest(dispatcher) {
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.cambiarContrasena(contrasena)
        viewModel.cambiarConfirmacion(contrasena)

        viewModel.configurar()
        runCurrent()

        assertEquals(
            EstadoLogin(
                modo = ModoLogin.INGRESO,
                correo = correoAdministrador,
                aviso = AvisoLogin.AdministradorCreado
            ),
            viewModel.estado.value
        )
        assertFalse(servicio.requiereConfiguracionInicial())
    }

    @Test
    fun configurarConContrasenaDebilYDistintaPublicaErroresSinCrearCuenta() = runTest(dispatcher) {
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.cambiarContrasena("corta")
        viewModel.cambiarConfirmacion("otra")

        viewModel.configurar()
        runCurrent()

        val estado: EstadoLogin = estadoDe(viewModel)
        assertEquals(setOf(ErrorCuenta.CONTRASENA_DEBIL, ErrorCuenta.CONTRASENAS_DISTINTAS), estado.errores)
        assertEquals(ModoLogin.CONFIGURACION_INICIAL, estado.modo)
        assertEquals("corta", estado.contrasena)
        assertEquals("otra", estado.confirmacion)
        assertFalse(estado.procesando)
        assertTrue(servicio.requiereConfiguracionInicial())
    }

    @Test
    fun configurarCuandoYaEstaConfiguradoPasaAIngresoConAvisoYaConfigurado() = runTest(dispatcher) {
        val viewModel: LoginViewModel = crearViewModel()
        configurarAdministrador()
        viewModel.cambiarContrasena("otraClave99")
        viewModel.cambiarConfirmacion("otraClave99")

        viewModel.configurar()
        runCurrent()

        val estado: EstadoLogin = estadoDe(viewModel)
        assertEquals(ModoLogin.INGRESO, estado.modo)
        assertEquals(AvisoLogin.YaConfigurado, estado.aviso)
        assertFalse(estado.procesando)
    }

    @Test
    fun ingresarConExitoPublicaLaCuentaEIngresoAtendidoLaLimpia() = runTest(dispatcher) {
        configurarAdministrador()
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.cambiarCorreo(correoAdministrador)
        viewModel.cambiarContrasena(contrasena)

        viewModel.ingresar()
        runCurrent()

        val cuenta: Cuenta = assertNotNull(viewModel.cuentaIngresada.value)
        assertEquals(correoAdministrador, cuenta.correo)
        assertEquals(Rol.PERSONAL, cuenta.rol)
        val estado: EstadoLogin = estadoDe(viewModel)
        assertEquals(correoAdministrador, estado.correo)
        assertEquals("", estado.contrasena)
        assertNull(estado.aviso)
        assertFalse(estado.procesando)

        viewModel.ingresoAtendido()

        assertNull(viewModel.cuentaIngresada.value)
    }

    @Test
    fun ingresarConCamposVaciosPublicaCamposVacios() = runTest(dispatcher) {
        configurarAdministrador()
        val viewModel: LoginViewModel = crearViewModel()

        viewModel.ingresar()
        runCurrent()

        val estado: EstadoLogin = estadoDe(viewModel)
        assertEquals(setOf(CampoLogin.CORREO, CampoLogin.CONTRASENA), estado.camposVacios)
        assertFalse(estado.procesando)
        assertNull(viewModel.cuentaIngresada.value)
    }

    @Test
    fun ingresarConContrasenaIncorrectaLimpiaContrasenaYConservaCorreo() = runTest(dispatcher) {
        configurarAdministrador()
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.cambiarCorreo(correoAdministrador)
        viewModel.cambiarContrasena(incorrecta)

        viewModel.ingresar()
        runCurrent()

        val estado: EstadoLogin = estadoDe(viewModel)
        assertEquals(AvisoLogin.Incorrecto, estado.aviso)
        assertEquals(correoAdministrador, estado.correo)
        assertEquals("", estado.contrasena)
        assertFalse(estado.procesando)
        assertNull(viewModel.cuentaIngresada.value)
    }

    @Test
    fun ingresarConCuentaBloqueadaAvisaMinutosRestantes() = runTest(dispatcher) {
        configurarAdministrador()
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.cambiarCorreo(correoAdministrador)
        repeat(4) { _: Int ->
            viewModel.cambiarContrasena(incorrecta)
            viewModel.ingresar()
            runCurrent()
            assertEquals(AvisoLogin.Incorrecto, estadoDe(viewModel).aviso)
        }

        viewModel.cambiarContrasena(incorrecta)
        viewModel.ingresar()
        runCurrent()

        val bloqueada: EstadoLogin = estadoDe(viewModel)
        assertEquals(AvisoLogin.Bloqueada(minutosRestantes = 5), bloqueada.aviso)
        assertEquals(correoAdministrador, bloqueada.correo)
        assertEquals("", bloqueada.contrasena)

        ahora += 90_000L
        viewModel.cambiarContrasena(contrasena)
        viewModel.ingresar()
        runCurrent()

        assertEquals(AvisoLogin.Bloqueada(minutosRestantes = 4), estadoDe(viewModel).aviso)
        assertNull(viewModel.cuentaIngresada.value)
    }

    @Test
    fun cambiarCorreoQuitaSuCampoVacioYElAviso() = runTest(dispatcher) {
        configurarAdministrador()
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.ingresar()
        runCurrent()

        viewModel.cambiarCorreo(correoAdministrador)

        assertEquals(setOf(CampoLogin.CONTRASENA), estadoDe(viewModel).camposVacios)

        viewModel.cambiarContrasena(incorrecta)
        viewModel.ingresar()
        runCurrent()
        assertEquals(AvisoLogin.Incorrecto, estadoDe(viewModel).aviso)

        viewModel.cambiarCorreo("otro@example.com")

        assertNull(estadoDe(viewModel).aviso)
    }

    @Test
    fun cambiarContrasenaYConfirmacionQuitanSuErrorYElAviso() = runTest(dispatcher) {
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.cambiarContrasena("corta")
        viewModel.cambiarConfirmacion("otra")
        viewModel.configurar()
        runCurrent()

        viewModel.cambiarContrasena(contrasena)
        assertEquals(setOf(ErrorCuenta.CONTRASENAS_DISTINTAS), estadoDe(viewModel).errores)

        viewModel.cambiarConfirmacion(contrasena)
        assertEquals(emptySet(), estadoDe(viewModel).errores)

        configurarAdministrador()
        viewModel.configurar()
        runCurrent()
        assertEquals(AvisoLogin.YaConfigurado, estadoDe(viewModel).aviso)

        viewModel.cambiarConfirmacion("")
        assertNull(estadoDe(viewModel).aviso)

        viewModel.cambiarCorreo(correoAdministrador)
        viewModel.cambiarContrasena(incorrecta)
        viewModel.ingresar()
        runCurrent()
        assertEquals(AvisoLogin.Incorrecto, estadoDe(viewModel).aviso)

        viewModel.cambiarContrasena(contrasena)
        assertNull(estadoDe(viewModel).aviso)
    }

    @Test
    fun enConfiguracionCampoInvalidoNoMuestraErrorHastaTocarloYCorregirloLoQuita() {
        val viewModel: LoginViewModel = crearViewModel()

        viewModel.cambiarContrasena("corta")
        assertEquals(emptySet(), estadoDe(viewModel).errores)

        viewModel.marcarTocado(CampoCuenta.CONTRASENA)
        assertEquals(setOf(ErrorCuenta.CONTRASENA_DEBIL), estadoDe(viewModel).errores)

        viewModel.cambiarContrasena(contrasena)
        assertEquals(emptySet(), estadoDe(viewModel).errores)
    }

    @Test
    fun enConfiguracionContrasenasDistintasSoloSeMarcanEnLaConfirmacionTocada() {
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.cambiarContrasena(contrasena)
        viewModel.cambiarConfirmacion("otra1234")

        viewModel.marcarTocado(CampoCuenta.CONTRASENA)
        assertEquals(emptySet(), estadoDe(viewModel).errores)

        viewModel.marcarTocado(CampoCuenta.CONFIRMACION)
        assertEquals(setOf(ErrorCuenta.CONTRASENAS_DISTINTAS), estadoDe(viewModel).errores)
    }

    @Test
    fun avisarContrasenaRestablecidaPoneSuAviso() {
        configurarAdministrador()
        val viewModel: LoginViewModel = crearViewModel()

        viewModel.avisarContrasenaRestablecida()

        assertEquals(
            EstadoLogin(modo = ModoLogin.INGRESO, aviso = AvisoLogin.ContrasenaRestablecida),
            viewModel.estado.value
        )
    }

    @Test
    fun segundaLlamadaMientrasProcesaSeIgnora() = runTest(dispatcher) {
        configurarAdministrador()
        val viewModel: LoginViewModel = crearViewModel()
        viewModel.cambiarCorreo(correoAdministrador)
        viewModel.cambiarContrasena(incorrecta)

        viewModel.ingresar()
        assertTrue(estadoDe(viewModel).procesando)
        viewModel.ingresar()
        runCurrent()

        val estado: EstadoLogin = estadoDe(viewModel)
        assertFalse(estado.procesando)
        assertEquals(AvisoLogin.Incorrecto, estado.aviso)
        assertEquals(1, assertNotNull(cuentaRepository.buscar(correoAdministrador)).intentosFallidos)
    }
}
