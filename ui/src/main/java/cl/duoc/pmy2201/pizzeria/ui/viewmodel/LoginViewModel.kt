package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.service.AutenticacionService
import cl.duoc.pmy2201.pizzeria.service.CampoLogin
import cl.duoc.pmy2201.pizzeria.service.ResultadoCuenta
import cl.duoc.pmy2201.pizzeria.service.ResultadoLogin
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado del formulario de login: la configuración inicial del administrador y el ingreso con correo y contraseña.
 * No aplica reglas de negocio: valida, configura e inicia sesión a través de [AutenticacionService].
 *
 * @param dispatcher Dispatcher donde se llama al servicio, porque calcular el hash de la contraseña tarda;
 * por defecto [Dispatchers.Default]. Se recibe por parámetro para poder reemplazarlo en las pruebas.
 */
class LoginViewModel(
    private val autenticacionService: AutenticacionService,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _estado: MutableLiveData<EstadoLogin> = MutableLiveData(
        EstadoLogin(
            modo = if (autenticacionService.requiereConfiguracionInicial()) {
                ModoLogin.CONFIGURACION_INICIAL
            } else {
                ModoLogin.INGRESO
            }
        )
    )

    /** Estado del formulario de login: modo, datos escritos, campos vacíos, errores, aviso y si está procesando. */
    val estado: LiveData<EstadoLogin> = _estado

    private val _cuentaIngresada: MutableLiveData<Cuenta?> = MutableLiveData(null)

    /**
     * Cuenta que acaba de iniciar sesión y aún no se atiende, o null si no hay ninguna.
     * Quien navega según su rol llama a [ingresoAtendido] para no navegar dos veces.
     */
    val cuentaIngresada: LiveData<Cuenta?> = _cuentaIngresada

    /** Cambia el correo y quita su campo vacío y el aviso. */
    fun cambiarCorreo(valor: String) {
        val estado: EstadoLogin = estadoActual()
        _estado.value = estado.copy(
            correo = valor,
            camposVacios = estado.camposVacios - CampoLogin.CORREO,
            aviso = null
        )
    }

    /** Cambia la contraseña y quita su campo vacío, su error y el aviso. */
    fun cambiarContrasena(valor: String) {
        val estado: EstadoLogin = estadoActual()
        _estado.value = estado.copy(
            contrasena = valor,
            camposVacios = estado.camposVacios - CampoLogin.CONTRASENA,
            errores = estado.errores - ErrorCuenta.CONTRASENA_DEBIL,
            aviso = null
        )
    }

    /** Cambia la confirmación de la contraseña y quita su error y el aviso. */
    fun cambiarConfirmacion(valor: String) {
        val estado: EstadoLogin = estadoActual()
        _estado.value = estado.copy(
            confirmacion = valor,
            errores = estado.errores - ErrorCuenta.CONTRASENAS_DISTINTAS,
            aviso = null
        )
    }

    /**
     * Inicia sesión con [AutenticacionService.iniciarSesion]; se ignora si ya hay una acción en curso.
     * Exitoso publica la cuenta en [cuentaIngresada]; Incorrecto o Bloqueada muestran su aviso.
     * Los tres limpian la contraseña y conservan el correo.
     */
    fun ingresar() {
        ejecutar(
            accion = { estado: EstadoLogin ->
                autenticacionService.iniciarSesion(correo = estado.correo, contrasena = estado.contrasena)
            },
            aplicar = { estado: EstadoLogin, resultado: ResultadoLogin ->
                when (resultado) {
                    is ResultadoLogin.Exitoso -> {
                        _cuentaIngresada.value = resultado.cuenta
                        estado.copy(contrasena = "", camposVacios = emptySet(), aviso = null)
                    }
                    is ResultadoLogin.DatosIncompletos -> estado.copy(camposVacios = resultado.campos, aviso = null)
                    is ResultadoLogin.Incorrecto ->
                        estado.copy(contrasena = "", camposVacios = emptySet(), aviso = AvisoLogin.Incorrecto)
                    is ResultadoLogin.Bloqueada -> estado.copy(
                        contrasena = "",
                        camposVacios = emptySet(),
                        aviso = AvisoLogin.Bloqueada(minutosRestantes = resultado.minutosRestantes)
                    )
                }
            }
        )
    }

    /**
     * Crea la cuenta del administrador con [AutenticacionService.configurarAdministrador]; se ignora si ya hay
     * una acción en curso. Exitoso pasa al ingreso con el correo del administrador escrito; YaConfigurado pasa
     * al ingreso con su aviso; Invalido muestra los errores.
     */
    fun configurar() {
        ejecutar(
            accion = { estado: EstadoLogin ->
                autenticacionService.configurarAdministrador(
                    contrasena = estado.contrasena,
                    confirmacion = estado.confirmacion
                )
            },
            aplicar = { estado: EstadoLogin, resultado: ResultadoCuenta ->
                when (resultado) {
                    is ResultadoCuenta.Exitoso -> estado.copy(
                        modo = ModoLogin.INGRESO,
                        correo = AutenticacionService.CORREO_ADMINISTRADOR,
                        contrasena = "",
                        confirmacion = "",
                        errores = emptySet(),
                        aviso = AvisoLogin.AdministradorCreado
                    )
                    is ResultadoCuenta.YaConfigurado -> estado.copy(
                        modo = ModoLogin.INGRESO,
                        errores = emptySet(),
                        aviso = AvisoLogin.YaConfigurado
                    )
                    is ResultadoCuenta.Invalido -> estado.copy(errores = resultado.errores, aviso = null)
                }
            }
        )
    }

    /** Muestra el aviso [AvisoLogin.ContrasenaRestablecida], al volver al login después de restablecer la contraseña. */
    fun avisarContrasenaRestablecida() {
        _estado.value = estadoActual().copy(aviso = AvisoLogin.ContrasenaRestablecida)
    }

    /** Deja [cuentaIngresada] en null después de navegar con la cuenta publicada. */
    fun ingresoAtendido() {
        _cuentaIngresada.value = null
    }

    private fun estadoActual(): EstadoLogin = _estado.value ?: EstadoLogin()

    /**
     * Marca el estado como procesando y ejecuta [accion] en [dispatcher] con el estado de ese momento.
     * Al terminar, publica lo que [aplicar] calcula sobre el estado vigente. Si ya hay una acción en curso, no hace nada.
     */
    private fun <T> ejecutar(accion: (EstadoLogin) -> T, aplicar: (EstadoLogin, T) -> EstadoLogin) {
        val estado: EstadoLogin = estadoActual()
        if (estado.procesando) return
        _estado.value = estado.copy(procesando = true)
        viewModelScope.launch {
            val resultado: T = withContext(dispatcher) { accion(estado) }
            _estado.value = aplicar(estadoActual(), resultado).copy(procesando = false)
        }
    }
}
