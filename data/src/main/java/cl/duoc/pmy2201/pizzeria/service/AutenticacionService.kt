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
import java.security.SecureRandom

/**
 * Cuentas y sesión: configuración inicial del administrador, registro de clientes, inicio y cierre de sesión,
 * y recuperación de contraseña con un código temporal. Las contraseñas y los códigos se guardan solo como hash.
 * [reloj] entrega la hora actual en milisegundos, para los bloqueos y el vencimiento de los códigos.
 */
class AutenticacionService(
    private val cuentaRepository: CuentaRepository,
    private val sesionRepository: SesionRepository,
    private val clienteService: ClienteService,
    private val reloj: () -> Long
) {

    /** Indica si falta crear la cuenta del administrador, es decir, si no hay ninguna cuenta [Rol.PERSONAL]. */
    fun requiereConfiguracionInicial(): Boolean = !cuentaRepository.existeCuentaCon(Rol.PERSONAL)

    /**
     * Crea la cuenta [Rol.PERSONAL] del administrador con [CORREO_ADMINISTRADOR], sin iniciar sesión.
     * Retorna [ResultadoCuenta.YaConfigurado] si ya hay una cuenta [Rol.PERSONAL], o [ResultadoCuenta.Invalido]
     * con los errores de [validarContrasena].
     */
    fun configurarAdministrador(contrasena: String, confirmacion: String): ResultadoCuenta {
        if (!requiereConfiguracionInicial()) return ResultadoCuenta.YaConfigurado

        val errores: Set<ErrorCuenta> = validarContrasena(contrasena = contrasena, confirmacion = confirmacion)
        if (errores.isNotEmpty()) return ResultadoCuenta.Invalido(errores = errores)

        cuentaRepository.guardar(crearCuenta(correo = CORREO_ADMINISTRADOR, rol = Rol.PERSONAL, contrasena = contrasena))
        return ResultadoCuenta.Exitoso
    }

    /**
     * Crea una cuenta [Rol.CLIENTE], agrega al cliente (si ya existía uno igual, se conserva ese) y deja su sesión
     * iniciada. Si hay datos inválidos retorna [ResultadoCuenta.Invalido] con todos los errores y no guarda nada;
     * el correo da a lo más uno, en este orden: [ErrorCuenta.CORREO_INVALIDO], [ErrorCuenta.CORREO_CORPORATIVO]
     * o [ErrorCuenta.CORREO_EN_USO].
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
            addAll(
                validarDatosCliente(
                    nombre = nombre,
                    telefono = telefono,
                    correo = correo,
                    direccion = direccion,
                    contrasena = contrasena,
                    confirmacion = confirmacion
                )
            )
            val correoSinErrores: Boolean =
                ErrorCuenta.CORREO_INVALIDO !in this && ErrorCuenta.CORREO_CORPORATIVO !in this
            if (correoSinErrores && cuentaRepository.buscar(correoNormalizado) != null) add(ErrorCuenta.CORREO_EN_USO)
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
     * Un correo inexistente y una contraseña incorrecta dan el mismo [ResultadoLogin.Incorrecto]; con un correo
     * inexistente igual se calcula un hash de relleno, para que el tiempo de respuesta no revele si la cuenta existe.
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

    /**
     * Genera un código de recuperación de 6 dígitos para la cuenta con [correo] y lo retorna para entregarlo al
     * usuario. Guarda solo su hash, con vencimiento en 10 minutos, y reemplaza cualquier código anterior.
     * Retorna null si [correo] está vacío o no tiene cuenta.
     */
    fun solicitarRecuperacion(correo: String): String? {
        if (correo.isBlank()) return null
        val cuenta: Cuenta = cuentaRepository.buscar(Cuenta.normalizarCorreo(correo)) ?: return null

        val codigo: String = SecureRandom().nextInt(LIMITE_CODIGO).toString().padStart(DIGITOS_CODIGO, '0')
        cuentaRepository.guardar(
            cuenta.copy(
                hashCodigo = HashContrasena.calcularHash(contrasena = codigo, sal = cuenta.sal),
                codigoVenceEn = reloj() + VIGENCIA_CODIGO,
                intentosCodigo = 0
            )
        )
        return codigo
    }

    /**
     * Cambia la contraseña de la cuenta con [correo] si [codigo] es su código de recuperación vigente.
     * Retorna [ResultadoCuenta.Invalido] con los errores de contraseña y [ErrorCuenta.CODIGO_INVALIDO] juntos.
     * Un código incorrecto suma un intento y al quinto se anula; uno correcto con contraseña inválida no se consume.
     * Al restablecer cambia la sal, borra el código y desbloquea la cuenta; no inicia sesión.
     */
    fun restablecerContrasena(correo: String, codigo: String, nueva: String, confirmacion: String): ResultadoCuenta {
        val cuenta: Cuenta? = cuentaRepository.buscar(Cuenta.normalizarCorreo(correo))
        val codigoValido: Boolean = cuenta != null && verificarCodigo(cuenta = cuenta, codigo = codigo, ahora = reloj())
        val errores: Set<ErrorCuenta> = buildSet {
            addAll(validarContrasena(contrasena = nueva, confirmacion = confirmacion))
            if (!codigoValido) add(ErrorCuenta.CODIGO_INVALIDO)
        }
        if (errores.isNotEmpty() || cuenta == null) return ResultadoCuenta.Invalido(errores = errores)

        val sal: String = HashContrasena.generarSal()
        cuentaRepository.guardar(
            cuenta.copy(
                sal = sal,
                hash = HashContrasena.calcularHash(contrasena = nueva, sal = sal),
                intentosFallidos = 0,
                bloqueadaHasta = null,
                hashCodigo = null,
                codigoVenceEn = null,
                intentosCodigo = 0
            )
        )
        return ResultadoCuenta.Exitoso
    }

    /**
     * Valida los datos de un cliente con las mismas reglas que [registrarCliente], sin guardar nada. No retorna
     * [ErrorCuenta.CORREO_EN_USO]: eso se revisa solo al crear la cuenta, porque consulta las cuentas guardadas.
     */
    fun validarDatosCliente(
        nombre: String,
        telefono: String,
        correo: String,
        direccion: String,
        contrasena: String,
        confirmacion: String
    ): Set<ErrorCuenta> = buildSet {
        if (!esNombreValido(nombre)) add(ErrorCuenta.NOMBRE_INVALIDO)
        if (normalizarTelefono(telefono) == null) add(ErrorCuenta.TELEFONO_INVALIDO)
        validarCorreoCliente(Cuenta.normalizarCorreo(correo))?.let { error: ErrorCuenta -> add(error) }
        if (!esDireccionValida(direccion)) add(ErrorCuenta.DIRECCION_INVALIDA)
        addAll(validarContrasena(contrasena = contrasena, confirmacion = confirmacion))
    }

    /**
     * Valida una contraseña y su confirmación: retorna [ErrorCuenta.CONTRASENA_DEBIL] y
     * [ErrorCuenta.CONTRASENAS_DISTINTAS] según correspondan.
     */
    fun validarContrasena(contrasena: String, confirmacion: String): Set<ErrorCuenta> = buildSet {
        if (!esContrasenaValida(contrasena)) add(ErrorCuenta.CONTRASENA_DEBIL)
        if (contrasena != confirmacion) add(ErrorCuenta.CONTRASENAS_DISTINTAS)
    }

    private fun validarCorreoCliente(correoNormalizado: String): ErrorCuenta? = when {
        !esCorreoValido(correoNormalizado) -> ErrorCuenta.CORREO_INVALIDO
        esCorreoCorporativo(correoNormalizado) -> ErrorCuenta.CORREO_CORPORATIVO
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

    /**
     * Indica si [codigo] es el código de recuperación vigente de [cuenta]. Si no hay código, venció o se agotaron
     * sus intentos, retorna false sin verificarlo. Si no coincide, suma un intento y al quinto borra el código.
     */
    private fun verificarCodigo(cuenta: Cuenta, codigo: String, ahora: Long): Boolean {
        val hashCodigo: String = cuenta.hashCodigo ?: return false
        val codigoVenceEn: Long = cuenta.codigoVenceEn ?: return false
        if (ahora >= codigoVenceEn || cuenta.intentosCodigo >= MAXIMO_INTENTOS_CODIGO) return false

        if (HashContrasena.verificar(contrasena = codigo.trim(), sal = cuenta.sal, hashGuardado = hashCodigo)) return true

        val intentos: Int = cuenta.intentosCodigo + 1
        val actualizada: Cuenta = if (intentos < MAXIMO_INTENTOS_CODIGO) {
            cuenta.copy(intentosCodigo = intentos)
        } else {
            cuenta.copy(intentosCodigo = intentos, hashCodigo = null, codigoVenceEn = null)
        }
        cuentaRepository.guardar(actualizada)
        return false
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
        private const val VIGENCIA_CODIGO: Long = 10 * MILISEGUNDOS_POR_MINUTO
        private const val MAXIMO_INTENTOS_CODIGO: Int = 5
        private const val LIMITE_CODIGO: Int = 1_000_000
        private const val DIGITOS_CODIGO: Int = 6

        /** Sal para el hash de relleno de [iniciarSesion] cuando el correo no existe. */
        private const val SAL_RELLENO: String = "00000000000000000000000000000000"

        /** Hash de relleno que acompaña a [SAL_RELLENO]; ninguna contraseña lo produce en la práctica. */
        private const val HASH_RELLENO: String = "0000000000000000000000000000000000000000000000000000000000000000"
    }
}
