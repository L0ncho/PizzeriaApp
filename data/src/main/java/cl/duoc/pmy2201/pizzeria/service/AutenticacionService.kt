package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.CuentaRepository
import cl.duoc.pmy2201.pizzeria.data.SesionRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.util.HashContrasena
import cl.duoc.pmy2201.pizzeria.util.esContrasenaValida
import cl.duoc.pmy2201.pizzeria.util.esCorreoCorporativo
import cl.duoc.pmy2201.pizzeria.util.esCorreoValido
import cl.duoc.pmy2201.pizzeria.util.esDireccionValida
import cl.duoc.pmy2201.pizzeria.util.esNombreValido
import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono

/**
 * Configuración inicial del administrador, registro de clientes, inicio y cierre de sesión.
 * No guarda datos propios: usa [cuentaRepository], [sesionRepository] y [clienteService].
 * [reloj] entrega la hora actual en milisegundos, para calcular los bloqueos.
 */
class AutenticacionService(
    private val cuentaRepository: CuentaRepository,
    private val sesionRepository: SesionRepository,
    private val clienteService: ClienteService,
    private val reloj: () -> Long
) {

    /** Indica si falta crear la cuenta del administrador: no existe ninguna cuenta [Rol.PERSONAL]. */
    fun requiereConfiguracionInicial(): Boolean = !cuentaRepository.existeCuentaCon(Rol.PERSONAL)

    /**
     * Crea la cuenta [Rol.PERSONAL] del administrador con [CORREO_ADMINISTRADOR], sin iniciar sesión.
     * Retorna [ResultadoCuenta.YaConfigurado] si ya hay una cuenta [Rol.PERSONAL], o [ResultadoCuenta.Invalido]
     * con [ErrorCuenta.CONTRASENA_DEBIL] y [ErrorCuenta.CONTRASENAS_DISTINTAS] según correspondan.
     */
    fun configurarAdministrador(contrasena: String, confirmacion: String): ResultadoCuenta {
        if (!requiereConfiguracionInicial()) return ResultadoCuenta.YaConfigurado

        val errores: Set<ErrorCuenta> = validarContrasena(contrasena = contrasena, confirmacion = confirmacion)
        if (errores.isNotEmpty()) return ResultadoCuenta.Invalido(errores = errores)

        cuentaRepository.guardar(crearCuenta(correo = CORREO_ADMINISTRADOR, rol = Rol.PERSONAL, contrasena = contrasena))
        return ResultadoCuenta.Exitoso
    }

    /**
     * Registra un cliente con su cuenta [Rol.CLIENTE] y deja su sesión iniciada.
     * Si hay datos inválidos retorna [ResultadoCuenta.Invalido] con todos los errores, a lo más uno por campo
     * (el correo da, en este orden, [ErrorCuenta.CORREO_INVALIDO], [ErrorCuenta.CORREO_CORPORATIVO] o
     * [ErrorCuenta.CORREO_EN_USO]), y no guarda nada.
     */
    fun registrarCliente(
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        contrasena: String,
        confirmacion: String
    ): ResultadoCuenta {
        val telefonoNormalizado: String? = normalizarTelefono(telefono)
        val correoNormalizado: String = Cuenta.normalizarCorreo(correo)
        val errores: Set<ErrorCuenta> = buildSet {
            if (!esNombreValido(nombre)) add(ErrorCuenta.NOMBRE_INVALIDO)
            if (telefonoNormalizado == null) add(ErrorCuenta.TELEFONO_INVALIDO)
            validarCorreoCliente(correoNormalizado)?.let { error: ErrorCuenta -> add(error) }
            if (!esDireccionValida(direccion)) add(ErrorCuenta.DIRECCION_INVALIDA)
            addAll(validarContrasena(contrasena = contrasena, confirmacion = confirmacion))
        }
        if (errores.isNotEmpty() || telefonoNormalizado == null) return ResultadoCuenta.Invalido(errores = errores)

        val cuenta: Cuenta = crearCuenta(correo = correoNormalizado, rol = Rol.CLIENTE, contrasena = contrasena)
        cuentaRepository.guardar(cuenta)
        clienteService.registrar(
            Cliente(
                nombre = nombre.trim(),
                telefono = telefonoNormalizado,
                correo = correoNormalizado,
                direccion = direccion.trim()
            )
        )
        sesionRepository.iniciar(cuenta)
        return ResultadoCuenta.Exitoso
    }

    /**
     * Inicia la sesión de la cuenta con [correo] si [contrasena] es correcta.
     * Un correo inexistente y una contraseña incorrecta dan el mismo [ResultadoLogin.Incorrecto].
     * Al quinto intento fallido seguido la cuenta queda bloqueada 5 minutos y sus intentos vuelven a 0;
     * mientras está bloqueada se retorna [ResultadoLogin.Bloqueada] sin verificar la contraseña.
     */
    fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin {
        val camposVacios: Set<CampoLogin> = buildSet {
            if (correo.isBlank()) add(CampoLogin.CORREO)
            if (contrasena.isEmpty()) add(CampoLogin.CONTRASENA)
        }
        if (camposVacios.isNotEmpty()) return ResultadoLogin.DatosIncompletos(campos = camposVacios)

        val cuenta: Cuenta? = cuentaRepository.buscar(Cuenta.normalizarCorreo(correo))
        if (cuenta == null) {
            HashContrasena.verificar(contrasena = contrasena, sal = SAL_RELLENO, hashGuardado = HASH_RELLENO)
            return ResultadoLogin.Incorrecto
        }

        val ahora: Long = reloj()
        val bloqueadaHasta: Long? = cuenta.bloqueadaHasta
        if (bloqueadaHasta != null && ahora < bloqueadaHasta) {
            return ResultadoLogin.Bloqueada(minutosRestantes = minutosHasta(momento = bloqueadaHasta, ahora = ahora))
        }

        if (!HashContrasena.verificar(contrasena = contrasena, sal = cuenta.sal, hashGuardado = cuenta.hash)) {
            return registrarIntentoFallido(cuenta = cuenta, ahora = ahora)
        }

        val actualizada: Cuenta = cuenta.copy(intentosFallidos = 0, bloqueadaHasta = null)
        cuentaRepository.guardar(actualizada)
        sesionRepository.iniciar(actualizada)
        return ResultadoLogin.Exitoso(cuenta = actualizada)
    }

    /** Cierra la sesión actual. */
    fun cerrarSesion() {
        sesionRepository.cerrar()
    }

    private fun validarContrasena(contrasena: String, confirmacion: String): Set<ErrorCuenta> = buildSet {
        if (!esContrasenaValida(contrasena)) add(ErrorCuenta.CONTRASENA_DEBIL)
        if (contrasena != confirmacion) add(ErrorCuenta.CONTRASENAS_DISTINTAS)
    }

    private fun validarCorreoCliente(correoNormalizado: String): ErrorCuenta? = when {
        !esCorreoValido(correoNormalizado) -> ErrorCuenta.CORREO_INVALIDO
        esCorreoCorporativo(correoNormalizado) -> ErrorCuenta.CORREO_CORPORATIVO
        cuentaRepository.buscar(correoNormalizado) != null -> ErrorCuenta.CORREO_EN_USO
        else -> null
    }

    private fun crearCuenta(correo: String, rol: Rol, contrasena: String): Cuenta {
        val sal: String = HashContrasena.generarSal()
        return Cuenta(
            correo = correo,
            rol = rol,
            sal = sal,
            hash = HashContrasena.calcularHash(contrasena = contrasena, sal = sal)
        )
    }

    /** Suma un intento fallido; al llegar a [MAXIMO_INTENTOS] bloquea la cuenta y reinicia sus intentos. */
    private fun registrarIntentoFallido(cuenta: Cuenta, ahora: Long): ResultadoLogin {
        val intentos: Int = cuenta.intentosFallidos + 1
        if (intentos < MAXIMO_INTENTOS) {
            cuentaRepository.guardar(cuenta.copy(intentosFallidos = intentos))
            return ResultadoLogin.Incorrecto
        }
        val bloqueadaHasta: Long = ahora + MINUTOS_BLOQUEO * MILISEGUNDOS_POR_MINUTO
        cuentaRepository.guardar(cuenta.copy(intentosFallidos = 0, bloqueadaHasta = bloqueadaHasta))
        return ResultadoLogin.Bloqueada(minutosRestantes = minutosHasta(momento = bloqueadaHasta, ahora = ahora))
    }

    /** Minutos que faltan desde [ahora] hasta [momento], redondeados hacia arriba para no mostrar 0 antes de tiempo. */
    private fun minutosHasta(momento: Long, ahora: Long): Int =
        ((momento - ahora + MILISEGUNDOS_POR_MINUTO - 1) / MILISEGUNDOS_POR_MINUTO).toInt()

    companion object {

        /** Correo de la cuenta del administrador, creada en la configuración inicial. */
        const val CORREO_ADMINISTRADOR: String = "administrador@lanonna.cl"

        private const val MAXIMO_INTENTOS: Int = 5
        private const val MINUTOS_BLOQUEO: Long = 5
        private const val MILISEGUNDOS_POR_MINUTO: Long = 60_000

        /** Sal de relleno: verificar contra ella cuando el correo no existe iguala el tiempo de respuesta y no lo revela. */
        private const val SAL_RELLENO: String = "00000000000000000000000000000000"

        /** Hash de relleno que acompaña a [SAL_RELLENO]; ninguna contraseña lo produce en la práctica. */
        private const val HASH_RELLENO: String = "0000000000000000000000000000000000000000000000000000000000000000"
    }
}
