package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.CuentaRepositoryFalso
import cl.duoc.pmy2201.pizzeria.data.SesionRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.util.HashContrasena
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AutenticacionServiceTest {

    private val nombre: String = "Ana Pérez"
    private val telefono: String = "+56931717552"
    private val correo: String = "ana@example.com"
    private val direccion: String = "Av. Siempre Viva 123"
    private val contrasena: String = "clave1234"
    private val cincoMinutos: Long = 5 * 60_000L
    private val diezMinutos: Long = 10 * 60_000L
    private val nuevaContrasena: String = "nueva5678"

    private var ahora: Long = 1_000_000L
    private val cuentaRepository: CuentaRepositoryFalso = CuentaRepositoryFalso()
    private val sesionRepository: SesionRepositoryEnMemoria = SesionRepositoryEnMemoria()
    private val clienteService: ClienteService = ClienteService(ClienteRepositoryEnMemoria())
    private val servicio: AutenticacionService = AutenticacionService(
        cuentaRepository = cuentaRepository,
        sesionRepository = sesionRepository,
        clienteService = clienteService,
        reloj = { ahora }
    )

    private fun registrar(
        nombre: String = this.nombre,
        telefono: String = this.telefono,
        correo: String = this.correo,
        direccion: String = this.direccion,
        contrasena: String = this.contrasena,
        confirmacion: String = contrasena
    ): ResultadoCuenta = servicio.registrarCliente(
        nombre = nombre,
        telefono = telefono,
        correo = correo,
        direccion = direccion,
        contrasena = contrasena,
        confirmacion = confirmacion
    )

    /** Registra a la clienta de ejemplo y cierra su sesión, para probar el inicio de sesión. */
    private fun registrarYCerrarSesion() {
        registrar()
        servicio.cerrarSesion()
    }

    private fun fallarIntentos(cantidad: Int): List<ResultadoLogin> = (1..cantidad).map { _: Int ->
        servicio.iniciarSesion(correo = correo, contrasena = "incorrecta1")
    }

    /** Pide un código de recuperación para [correo] y comprueba que se generó. */
    private fun codigoPara(correo: String = this.correo): String = assertNotNull(servicio.solicitarRecuperacion(correo))

    /** Retorna un código de 6 dígitos distinto de [codigo], cambiando su último dígito. */
    private fun codigoDistintoDe(codigo: String): String {
        val ultimo: Char = codigo.last()
        val otro: Char = if (ultimo == '9') '0' else ultimo + 1
        return codigo.dropLast(1) + otro
    }

    private fun restablecer(
        codigo: String,
        nueva: String = nuevaContrasena,
        confirmacion: String = nueva,
        correo: String = this.correo
    ): ResultadoCuenta = servicio.restablecerContrasena(
        correo = correo,
        codigo = codigo,
        nueva = nueva,
        confirmacion = confirmacion
    )

    private fun erroresDe(resultado: ResultadoCuenta): Set<ErrorCuenta> = assertIs<ResultadoCuenta.Invalido>(resultado).errores

    private fun assertNadaRegistrado() {
        assertEquals(0, cuentaRepository.cantidad())
        assertTrue(clienteService.clientesDelDia().isEmpty())
        assertNull(sesionRepository.sesion.value)
    }

    // Configuración inicial

    @Test
    fun sinCuentasRequiereConfiguracionInicial() {
        assertTrue(servicio.requiereConfiguracionInicial())
    }

    @Test
    fun configurarAdministradorCreaLaCuentaPersonalYYaNoRequiereConfiguracion() {
        val resultado: ResultadoCuenta = servicio.configurarAdministrador(contrasena = contrasena, confirmacion = contrasena)

        val cuenta: Cuenta? = cuentaRepository.buscar(AutenticacionService.CORREO_ADMINISTRADOR)
        assertEquals(ResultadoCuenta.Exitoso, resultado)
        assertNotNull(cuenta)
        assertEquals(Rol.PERSONAL, cuenta.rol)
        assertTrue(HashContrasena.verificar(contrasena = contrasena, sal = cuenta.sal, hashGuardado = cuenta.hash))
        assertFalse(servicio.requiereConfiguracionInicial())
        assertNull(sesionRepository.sesion.value)
    }

    @Test
    fun configurarAdministradorPorSegundaVezDaYaConfiguradoYNoCambiaLaCuenta() {
        servicio.configurarAdministrador(contrasena = contrasena, confirmacion = contrasena)
        val original: Cuenta? = cuentaRepository.buscar(AutenticacionService.CORREO_ADMINISTRADOR)

        val resultado: ResultadoCuenta = servicio.configurarAdministrador(contrasena = "otraClave99", confirmacion = "otraClave99")

        assertEquals(ResultadoCuenta.YaConfigurado, resultado)
        assertEquals(original, cuentaRepository.buscar(AutenticacionService.CORREO_ADMINISTRADOR))
        assertEquals(1, cuentaRepository.cantidad())
    }

    @Test
    fun configurarAdministradorConContrasenaDebilNoCreaLaCuenta() {
        val resultado: ResultadoCuenta = servicio.configurarAdministrador(contrasena = "corta1", confirmacion = "corta1")

        assertEquals(setOf(ErrorCuenta.CONTRASENA_DEBIL), erroresDe(resultado))
        assertTrue(servicio.requiereConfiguracionInicial())
    }

    @Test
    fun configurarAdministradorConContrasenasDistintasNoCreaLaCuenta() {
        val resultado: ResultadoCuenta = servicio.configurarAdministrador(contrasena = contrasena, confirmacion = "clave9999")

        assertEquals(setOf(ErrorCuenta.CONTRASENAS_DISTINTAS), erroresDe(resultado))
        assertTrue(servicio.requiereConfiguracionInicial())
    }

    // Registro de clientes

    @Test
    fun registrarClienteCreaLaCuentaElClienteYIniciaSesion() {
        val resultado: ResultadoCuenta = registrar(
            nombre = "  Ana Pérez ",
            telefono = "9 3171 7552",
            correo = "  ANA@Example.com ",
            direccion = " Av. Siempre Viva 123 "
        )

        val cuenta: Cuenta? = cuentaRepository.buscar(correo)
        val cliente: Cliente? = clienteService.ultimoRegistrado()
        assertEquals(ResultadoCuenta.Exitoso, resultado)
        assertNotNull(cuenta)
        assertEquals(Rol.CLIENTE, cuenta.rol)
        assertEquals(cuenta, sesionRepository.sesion.value)
        assertNotNull(cliente)
        assertEquals(nombre, cliente.nombre)
        assertEquals(telefono, cliente.telefono)
        assertEquals(correo, cliente.correo)
        assertEquals(direccion, cliente.direccion)
    }

    @Test
    fun registrarConNombreInvalidoDaNombreInvalido() {
        assertEquals(setOf(ErrorCuenta.NOMBRE_INVALIDO), erroresDe(registrar(nombre = "Ana2")))
        assertNadaRegistrado()
    }

    @Test
    fun registrarConTelefonoInvalidoDaTelefonoInvalido() {
        assertEquals(setOf(ErrorCuenta.TELEFONO_INVALIDO), erroresDe(registrar(telefono = "12345")))
        assertNadaRegistrado()
    }

    @Test
    fun registrarConCorreoInvalidoDaCorreoInvalido() {
        assertEquals(setOf(ErrorCuenta.CORREO_INVALIDO), erroresDe(registrar(correo = "ana@")))
        assertNadaRegistrado()
    }

    @Test
    fun registrarConCorreoVacioDaCorreoInvalido() {
        assertEquals(setOf(ErrorCuenta.CORREO_INVALIDO), erroresDe(registrar(correo = "  ")))
        assertNadaRegistrado()
    }

    @Test
    fun registrarConDireccionInvalidaDaDireccionInvalida() {
        assertEquals(setOf(ErrorCuenta.DIRECCION_INVALIDA), erroresDe(registrar(direccion = "1234")))
        assertNadaRegistrado()
    }

    @Test
    fun registrarConContrasenaDebilDaContrasenaDebil() {
        assertEquals(setOf(ErrorCuenta.CONTRASENA_DEBIL), erroresDe(registrar(contrasena = "soloLetras")))
        assertNadaRegistrado()
    }

    @Test
    fun registrarConContrasenasDistintasDaContrasenasDistintas() {
        assertEquals(setOf(ErrorCuenta.CONTRASENAS_DISTINTAS), erroresDe(registrar(confirmacion = "clave4321")))
        assertNadaRegistrado()
    }

    @Test
    fun registrarConCorreoCorporativoDaCorreoCorporativo() {
        assertEquals(setOf(ErrorCuenta.CORREO_CORPORATIVO), erroresDe(registrar(correo = "Juan@LaNonna.cl")))
        assertNadaRegistrado()
    }

    @Test
    fun registrarConCorreoYaUsadoDaCorreoEnUso() {
        registrarYCerrarSesion()

        val resultado: ResultadoCuenta = registrar(nombre = "Pedro Soto", correo = " ANA@example.com")

        assertEquals(setOf(ErrorCuenta.CORREO_EN_USO), erroresDe(resultado))
        assertEquals(1, cuentaRepository.cantidad())
        assertEquals(1, clienteService.clientesDelDia().size)
        assertNull(sesionRepository.sesion.value)
    }

    @Test
    fun registrarConVariosDatosInvalidosLosJuntaTodos() {
        val resultado: ResultadoCuenta = registrar(
            nombre = "A1",
            telefono = "123",
            correo = "malo",
            direccion = "12",
            contrasena = "corta",
            confirmacion = "otra"
        )

        assertEquals(
            setOf(
                ErrorCuenta.NOMBRE_INVALIDO,
                ErrorCuenta.TELEFONO_INVALIDO,
                ErrorCuenta.CORREO_INVALIDO,
                ErrorCuenta.DIRECCION_INVALIDA,
                ErrorCuenta.CONTRASENA_DEBIL,
                ErrorCuenta.CONTRASENAS_DISTINTAS
            ),
            erroresDe(resultado)
        )
        assertNadaRegistrado()
    }

    @Test
    fun validarDatosClienteRetornaLosErroresDeCadaCampoYNoGuardaNada() {
        val invalidos: Set<ErrorCuenta> = servicio.validarDatosCliente(
            nombre = "A1",
            telefono = "123",
            correo = "malo",
            direccion = "12",
            contrasena = "corta",
            confirmacion = "otra"
        )
        val validos: Set<ErrorCuenta> = servicio.validarDatosCliente(
            nombre = nombre,
            telefono = telefono,
            correo = correo,
            direccion = direccion,
            contrasena = contrasena,
            confirmacion = contrasena
        )

        assertEquals(
            setOf(
                ErrorCuenta.NOMBRE_INVALIDO,
                ErrorCuenta.TELEFONO_INVALIDO,
                ErrorCuenta.CORREO_INVALIDO,
                ErrorCuenta.DIRECCION_INVALIDA,
                ErrorCuenta.CONTRASENA_DEBIL,
                ErrorCuenta.CONTRASENAS_DISTINTAS
            ),
            invalidos
        )
        assertTrue(validos.isEmpty())
        assertNadaRegistrado()
    }

    @Test
    fun validarDatosClienteNoRetornaCorreoEnUsoAunqueElCorreoExista() {
        registrarYCerrarSesion()

        val errores: Set<ErrorCuenta> = servicio.validarDatosCliente(
            nombre = nombre,
            telefono = telefono,
            correo = correo,
            direccion = direccion,
            contrasena = contrasena,
            confirmacion = contrasena
        )

        assertTrue(errores.isEmpty())
    }

    @Test
    fun validarContrasenaRetornaSusDosErrores() {
        assertEquals(
            setOf(ErrorCuenta.CONTRASENA_DEBIL, ErrorCuenta.CONTRASENAS_DISTINTAS),
            servicio.validarContrasena(contrasena = "corta", confirmacion = "otra")
        )
    }

    // Inicio de sesión

    @Test
    fun iniciarSesionCorrectaIniciaLaSesion() {
        registrarYCerrarSesion()

        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = "  ANA@Example.com ", contrasena = contrasena)

        val exitoso: ResultadoLogin.Exitoso = assertIs<ResultadoLogin.Exitoso>(resultado)
        assertEquals(correo, exitoso.cuenta.correo)
        assertEquals(exitoso.cuenta, sesionRepository.sesion.value)
    }

    @Test
    fun iniciarSesionConCorreoVacioDaDatosIncompletos() {
        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = "  ", contrasena = contrasena)

        assertEquals(ResultadoLogin.DatosIncompletos(campos = setOf(CampoLogin.CORREO)), resultado)
    }

    @Test
    fun iniciarSesionConContrasenaVaciaDaDatosIncompletos() {
        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = correo, contrasena = "")

        assertEquals(ResultadoLogin.DatosIncompletos(campos = setOf(CampoLogin.CONTRASENA)), resultado)
    }

    @Test
    fun iniciarSesionConAmbosCamposVaciosLosInformaJuntos() {
        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = "", contrasena = "")

        assertEquals(ResultadoLogin.DatosIncompletos(campos = setOf(CampoLogin.CORREO, CampoLogin.CONTRASENA)), resultado)
    }

    @Test
    fun iniciarSesionConContrasenaIncorrectaDaIncorrectoYSumaUnIntento() {
        registrarYCerrarSesion()

        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = correo, contrasena = "incorrecta1")

        assertEquals(ResultadoLogin.Incorrecto, resultado)
        assertEquals(1, cuentaRepository.buscar(correo)?.intentosFallidos)
        assertNull(sesionRepository.sesion.value)
    }

    @Test
    fun iniciarSesionConCorreoInexistenteDaIncorrecto() {
        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = "nadie@example.com", contrasena = contrasena)

        assertEquals(ResultadoLogin.Incorrecto, resultado)
        assertNull(sesionRepository.sesion.value)
    }

    @Test
    fun correoInexistenteConLaContrasenaDeOtraCuentaSigueDandoIncorrecto() {
        registrarYCerrarSesion()

        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = "pedro@example.com", contrasena = contrasena)

        assertEquals(ResultadoLogin.Incorrecto, resultado)
        assertNull(sesionRepository.sesion.value)
        assertEquals(1, cuentaRepository.cantidad())
    }

    @Test
    fun alQuintoIntentoFallidoLaCuentaQuedaBloqueadaCincoMinutos() {
        registrarYCerrarSesion()

        val resultados: List<ResultadoLogin> = fallarIntentos(5)

        val cuenta: Cuenta? = cuentaRepository.buscar(correo)
        assertEquals(List(4) { _: Int -> ResultadoLogin.Incorrecto }, resultados.take(4))
        assertEquals(ResultadoLogin.Bloqueada(minutosRestantes = 5), resultados.last())
        assertNotNull(cuenta)
        assertEquals(0, cuenta.intentosFallidos)
        assertEquals(ahora + cincoMinutos, cuenta.bloqueadaHasta)
    }

    @Test
    fun cuentaBloqueadaNoIniciaSesionAunqueLaContrasenaSeaCorrecta() {
        registrarYCerrarSesion()
        fallarIntentos(5)
        ahora += 60_000L

        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = correo, contrasena = contrasena)

        assertEquals(ResultadoLogin.Bloqueada(minutosRestantes = 4), resultado)
        assertNull(sesionRepository.sesion.value)
    }

    @Test
    fun minutosRestantesSeRedondeanHaciaArriba() {
        registrarYCerrarSesion()
        fallarIntentos(5)

        ahora += 1L
        val casiCinco: ResultadoLogin = servicio.iniciarSesion(correo = correo, contrasena = contrasena)
        ahora += cincoMinutos - 2L
        val ultimoMilisegundo: ResultadoLogin = servicio.iniciarSesion(correo = correo, contrasena = contrasena)

        assertEquals(ResultadoLogin.Bloqueada(minutosRestantes = 5), casiCinco)
        assertEquals(ResultadoLogin.Bloqueada(minutosRestantes = 1), ultimoMilisegundo)
    }

    @Test
    fun pasadosCincoMinutosLaCuentaSeDesbloquea() {
        registrarYCerrarSesion()
        fallarIntentos(5)
        ahora += cincoMinutos

        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = correo, contrasena = contrasena)

        val exitoso: ResultadoLogin.Exitoso = assertIs<ResultadoLogin.Exitoso>(resultado)
        assertNull(exitoso.cuenta.bloqueadaHasta)
        assertEquals(exitoso.cuenta, sesionRepository.sesion.value)
    }

    @Test
    fun trasElDesbloqueoUnFalloNoVuelveABloquear() {
        registrarYCerrarSesion()
        fallarIntentos(5)
        ahora += cincoMinutos

        val resultado: ResultadoLogin = servicio.iniciarSesion(correo = correo, contrasena = "incorrecta1")

        assertEquals(ResultadoLogin.Incorrecto, resultado)
        assertEquals(1, cuentaRepository.buscar(correo)?.intentosFallidos)
    }

    @Test
    fun iniciarSesionCorrectaReiniciaLosIntentosFallidos() {
        registrarYCerrarSesion()
        fallarIntentos(4)
        servicio.iniciarSesion(correo = correo, contrasena = contrasena)
        servicio.cerrarSesion()

        val resultados: List<ResultadoLogin> = fallarIntentos(4)

        assertEquals(ResultadoLogin.Incorrecto, resultados.last())
        assertEquals(4, cuentaRepository.buscar(correo)?.intentosFallidos)
    }

    // Recuperación de contraseña

    @Test
    fun solicitarRecuperacionConCorreoExistenteRetornaSeisDigitosYGuardaSoloSuHash() {
        registrarYCerrarSesion()

        val codigo: String = codigoPara(" ANA@example.com ")

        val cuenta: Cuenta = assertNotNull(cuentaRepository.buscar(correo))
        val hashCodigo: String = assertNotNull(cuenta.hashCodigo)
        assertTrue(Regex("""\d{6}""").matches(codigo))
        assertNotEquals(codigo, hashCodigo)
        assertTrue(HashContrasena.verificar(contrasena = codigo, sal = cuenta.sal, hashGuardado = hashCodigo))
        assertEquals(ahora + diezMinutos, cuenta.codigoVenceEn)
        assertEquals(0, cuenta.intentosCodigo)
    }

    @Test
    fun solicitarRecuperacionConCorreoInexistenteRetornaNull() {
        registrarYCerrarSesion()

        assertNull(servicio.solicitarRecuperacion("nadie@example.com"))
    }

    @Test
    fun solicitarRecuperacionConCorreoVacioRetornaNull() {
        registrarYCerrarSesion()

        assertNull(servicio.solicitarRecuperacion("  "))
    }

    @Test
    fun restablecerConCodigoCorrectoCambiaLaContrasena() {
        registrarYCerrarSesion()
        val codigo: String = codigoPara()

        val resultado: ResultadoCuenta = restablecer(codigo)

        val cuenta: Cuenta = assertNotNull(cuentaRepository.buscar(correo))
        assertEquals(ResultadoCuenta.Exitoso, resultado)
        assertNull(sesionRepository.sesion.value)
        assertNull(cuenta.hashCodigo)
        assertNull(cuenta.codigoVenceEn)
        assertEquals(ResultadoLogin.Incorrecto, servicio.iniciarSesion(correo = correo, contrasena = contrasena))
        assertIs<ResultadoLogin.Exitoso>(servicio.iniciarSesion(correo = correo, contrasena = nuevaContrasena))
    }

    @Test
    fun restablecerConCodigoIncorrectoDaCodigoInvalidoYSumaUnIntento() {
        registrarYCerrarSesion()
        val hashOriginal: String? = cuentaRepository.buscar(correo)?.hash
        val codigo: String = codigoPara()

        val resultado: ResultadoCuenta = restablecer(codigoDistintoDe(codigo))

        val cuenta: Cuenta = assertNotNull(cuentaRepository.buscar(correo))
        assertEquals(setOf(ErrorCuenta.CODIGO_INVALIDO), erroresDe(resultado))
        assertEquals(1, cuenta.intentosCodigo)
        assertEquals(hashOriginal, cuenta.hash)
    }

    @Test
    fun restablecerConCodigoVencidoALosDiezMinutosDaCodigoInvalido() {
        registrarYCerrarSesion()
        val codigo: String = codigoPara()
        ahora += diezMinutos

        val resultado: ResultadoCuenta = restablecer(codigo)

        assertEquals(setOf(ErrorCuenta.CODIGO_INVALIDO), erroresDe(resultado))
        assertEquals(0, cuentaRepository.buscar(correo)?.intentosCodigo)
    }

    @Test
    fun cincoCodigosIncorrectosAnulanElCodigoAunqueLuegoSeUseElCorrecto() {
        registrarYCerrarSesion()
        val hashOriginal: String? = cuentaRepository.buscar(correo)?.hash
        val codigo: String = codigoPara()
        repeat(5) { _: Int -> restablecer(codigoDistintoDe(codigo)) }

        val resultado: ResultadoCuenta = restablecer(codigo)

        val cuenta: Cuenta = assertNotNull(cuentaRepository.buscar(correo))
        assertEquals(setOf(ErrorCuenta.CODIGO_INVALIDO), erroresDe(resultado))
        assertNull(cuenta.hashCodigo)
        assertNull(cuenta.codigoVenceEn)
        assertEquals(hashOriginal, cuenta.hash)
    }

    @Test
    fun unNuevoCodigoReemplazaAlAnterior() {
        registrarYCerrarSesion()
        val primero: String = codigoPara()
        var segundo: String = codigoPara()
        while (segundo == primero) segundo = codigoPara()

        val conPrimero: ResultadoCuenta = restablecer(primero)
        val conSegundo: ResultadoCuenta = restablecer(segundo)

        assertEquals(setOf(ErrorCuenta.CODIGO_INVALIDO), erroresDe(conPrimero))
        assertEquals(ResultadoCuenta.Exitoso, conSegundo)
    }

    @Test
    fun codigoCorrectoConContrasenaDebilNoConsumeElCodigo() {
        registrarYCerrarSesion()
        val codigo: String = codigoPara()

        val conDebil: ResultadoCuenta = restablecer(codigo, nueva = "corta")

        val cuenta: Cuenta = assertNotNull(cuentaRepository.buscar(correo))
        assertEquals(setOf(ErrorCuenta.CONTRASENA_DEBIL), erroresDe(conDebil))
        assertNotNull(cuenta.hashCodigo)
        assertEquals(0, cuenta.intentosCodigo)
        assertEquals(ResultadoCuenta.Exitoso, restablecer(codigo))
    }

    @Test
    fun restablecerSinCuentaDaCodigoInvalido() {
        val resultado: ResultadoCuenta = restablecer(codigo = "123456", correo = "nadie@example.com")

        assertEquals(setOf(ErrorCuenta.CODIGO_INVALIDO), erroresDe(resultado))
        assertEquals(0, cuentaRepository.cantidad())
    }

    @Test
    fun restablecerJuntaErroresDeCodigoYContrasena() {
        registrarYCerrarSesion()
        val codigo: String = codigoPara()

        val resultado: ResultadoCuenta = restablecer(codigoDistintoDe(codigo), nueva = "corta", confirmacion = "otra")

        assertEquals(
            setOf(ErrorCuenta.CONTRASENA_DEBIL, ErrorCuenta.CONTRASENAS_DISTINTAS, ErrorCuenta.CODIGO_INVALIDO),
            erroresDe(resultado)
        )
    }

    @Test
    fun restablecerDesbloqueaUnaCuentaBloqueada() {
        registrarYCerrarSesion()
        fallarIntentos(5)
        val codigo: String = codigoPara()

        val resultado: ResultadoCuenta = restablecer(codigo)

        val cuenta: Cuenta = assertNotNull(cuentaRepository.buscar(correo))
        assertEquals(ResultadoCuenta.Exitoso, resultado)
        assertNull(cuenta.bloqueadaHasta)
        assertEquals(0, cuenta.intentosFallidos)
        assertIs<ResultadoLogin.Exitoso>(servicio.iniciarSesion(correo = correo, contrasena = nuevaContrasena))
    }

    // Cierre de sesión

    @Test
    fun cerrarSesionDejaLaSesionEnNull() {
        registrar()

        servicio.cerrarSesion()

        assertNull(sesionRepository.sesion.value)
    }
}
