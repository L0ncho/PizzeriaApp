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

private val CAMPOS_CONFIGURACION: Set<CampoCuenta> = setOf(CampoCuenta.CONTRASENA, CampoCuenta.CONFIRMACION)

/**
 * Estado del formulario de login: la configuración inicial del administrador y el ingreso con correo y contraseña.
 * No aplica reglas de negocio: valida, configura e inicia sesión a través de [AutenticacionService].
 *
 * En [ModoLogin.CONFIGURACION_INICIAL] los errores se muestran en tiempo real, como en el formulario de pedido:
 * los de [AutenticacionService.validarContrasena] de los campos tocados, más los del último envío hasta que se edite
 * su campo. En [ModoLogin.INGRESO] no hay errores por campo, solo [EstadoLogin.camposVacios] y el aviso.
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

    /** Campos de la configuración inicial que ya perdieron el foco o se revisaron con [configurar]. */
    private var camposTocados: Set<CampoCuenta> = emptySet()

    /** Errores de la última configuración enviada que aún no se corrigen editando su campo. */
    private var erroresEnvio: Set<ErrorCuenta> = emptySet()

    /** Cambia el correo y quita su campo vacío y el aviso. */
    fun cambiarCorreo(valor: String) {
        val estado: EstadoLogin = estadoActual()
        publicar(
            estado.copy(
                correo = valor,
                camposVacios = estado.camposVacios - CampoLogin.CORREO,
                aviso = null
            )
        )
    }

    /** Cambia la contraseña, quita su campo vacío y el aviso, y recalcula los errores. */
    fun cambiarContrasena(valor: String) {
        val estado: EstadoLogin = estadoActual()
        erroresEnvio = quitarErroresDe(erroresEnvio, CampoCuenta.CONTRASENA)
        publicar(
            estado.copy(
                contrasena = valor,
                camposVacios = estado.camposVacios - CampoLogin.CONTRASENA,
                aviso = null
            )
        )
    }

    /** Cambia la confirmación de la contraseña, quita el aviso y recalcula los errores. */
    fun cambiarConfirmacion(valor: String) {
        erroresEnvio = quitarErroresDe(erroresEnvio, CampoCuenta.CONFIRMACION)
        publicar(estadoActual().copy(confirmacion = valor, aviso = null))
    }

    /** Marca [campo] como tocado: desde ahora, en la configuración inicial, muestra su error mientras sea inválido. */
    fun marcarTocado(campo: CampoCuenta) {
        camposTocados = camposTocados + campo
        publicar(estadoActual())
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
     * una acción en curso. Marca la contraseña y la confirmación como tocadas. Exitoso pasa al ingreso con el correo
     * del administrador escrito; YaConfigurado pasa al ingreso con su aviso; Invalido muestra los errores.
     * Al pasar al ingreso se limpian los campos tocados.
     */
    fun configurar() {
        if (estadoActual().procesando) return
        camposTocados = camposTocados + CAMPOS_CONFIGURACION
        publicar(estadoActual())
        ejecutar(
            accion = { estado: EstadoLogin ->
                autenticacionService.configurarAdministrador(
                    contrasena = estado.contrasena,
                    confirmacion = estado.confirmacion
                )
            },
            aplicar = { estado: EstadoLogin, resultado: ResultadoCuenta ->
                when (resultado) {
                    is ResultadoCuenta.Exitoso -> {
                        limpiarValidacion()
                        estado.copy(
                            modo = ModoLogin.INGRESO,
                            correo = AutenticacionService.CORREO_ADMINISTRADOR,
                            contrasena = "",
                            confirmacion = "",
                            aviso = AvisoLogin.AdministradorCreado
                        )
                    }
                    is ResultadoCuenta.YaConfigurado -> {
                        limpiarValidacion()
                        estado.copy(modo = ModoLogin.INGRESO, aviso = AvisoLogin.YaConfigurado)
                    }
                    is ResultadoCuenta.Invalido -> {
                        erroresEnvio = resultado.errores
                        estado.copy(aviso = null)
                    }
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

    /** Olvida los campos tocados y los errores del último envío, al dejar la configuración inicial. */
    private fun limpiarValidacion() {
        camposTocados = emptySet()
        erroresEnvio = emptySet()
    }

    /**
     * Publica [estado] con los errores recalculados. Solo la configuración inicial tiene errores por campo;
     * en el ingreso quedan vacíos.
     */
    private fun publicar(estado: EstadoLogin) {
        val errores: Set<ErrorCuenta> = if (estado.modo == ModoLogin.CONFIGURACION_INICIAL) {
            erroresVisibles(
                validacion = autenticacionService.validarContrasena(
                    contrasena = estado.contrasena,
                    confirmacion = estado.confirmacion
                ),
                tocados = camposTocados,
                erroresEnvio = erroresEnvio
            )
        } else {
            emptySet()
        }
        _estado.value = estado.copy(errores = errores)
    }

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
            publicar(aplicar(estadoActual(), resultado).copy(procesando = false))
        }
    }
}
