package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.service.AutenticacionService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCuenta
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CAMPOS_RESTABLECER: Set<CampoCuenta> =
    setOf(CampoCuenta.CODIGO, CampoCuenta.CONTRASENA, CampoCuenta.CONFIRMACION)

/**
 * Estado del formulario de recuperación de contraseña: pedir un código y restablecer la contraseña con él.
 * No aplica reglas de negocio: genera el código y restablece a través de [AutenticacionService].
 *
 * En [PasoRecuperacion.RESTABLECER] los errores se muestran en tiempo real, como en el formulario de pedido:
 * los de [AutenticacionService.validarContrasena] de los campos tocados, más los del último envío (por ejemplo
 * [ErrorCuenta.CODIGO_INVALIDO]) hasta que se edite su campo. Al cambiar de paso o terminar se olvidan los tocados.
 *
 * @param dispatcher Dispatcher donde se llama al servicio, porque calcular los hashes tarda;
 * por defecto [Dispatchers.Default]. Se recibe por parámetro para poder reemplazarlo en las pruebas.
 */
class RecuperacionViewModel(
    private val autenticacionService: AutenticacionService,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _estado: MutableLiveData<EstadoRecuperacion> = MutableLiveData(EstadoRecuperacion())

    /** Estado del formulario: paso, datos escritos, errores, si se pidió un código y si está procesando. */
    val estado: LiveData<EstadoRecuperacion> = _estado

    private val _codigoPorNotificar: MutableLiveData<CodigoParaNotificar?> = MutableLiveData(null)

    /**
     * Código recién generado que aún no se notifica, o null si no hay ninguno.
     * Quien lo notifica llama a [codigoNotificado] para no notificarlo dos veces.
     */
    val codigoPorNotificar: LiveData<CodigoParaNotificar?> = _codigoPorNotificar

    private val _contrasenaRestablecida: MutableLiveData<Boolean> = MutableLiveData(false)

    /**
     * Indica si la contraseña se acaba de restablecer y aún no se atiende.
     * Quien navega llama a [restablecimientoAtendido] para no navegar dos veces.
     */
    val contrasenaRestablecida: LiveData<Boolean> = _contrasenaRestablecida

    /** Campos de [PasoRecuperacion.RESTABLECER] que ya perdieron el foco o se revisaron con [restablecer]. */
    private var camposTocados: Set<CampoCuenta> = emptySet()

    /** Errores del último envío que aún no se corrigen editando su campo. */
    private var erroresEnvio: Set<ErrorCuenta> = emptySet()

    /** Cambia el correo y quita su error. */
    fun cambiarCorreo(valor: String) {
        cambiarCampo(CampoCuenta.CORREO, estadoActual().copy(correo = valor))
    }

    /** Cambia el código y quita su error. */
    fun cambiarCodigo(valor: String) {
        cambiarCampo(CampoCuenta.CODIGO, estadoActual().copy(codigo = valor))
    }

    /** Cambia la nueva contraseña y recalcula los errores. */
    fun cambiarNueva(valor: String) {
        cambiarCampo(CampoCuenta.CONTRASENA, estadoActual().copy(nueva = valor))
    }

    /** Cambia la confirmación de la nueva contraseña y recalcula los errores. */
    fun cambiarConfirmacion(valor: String) {
        cambiarCampo(CampoCuenta.CONFIRMACION, estadoActual().copy(confirmacion = valor))
    }

    /** Marca [campo] como tocado: desde ahora, al restablecer, muestra su error mientras su valor sea inválido. */
    fun marcarTocado(campo: CampoCuenta) {
        camposTocados = camposTocados + campo
        publicar(estadoActual())
    }

    /**
     * Pide un código con [AutenticacionService.solicitarRecuperacion]; se ignora si ya hay una acción en curso.
     * Con el correo vacío muestra su error sin llamar al servicio. Si no, pasa a [PasoRecuperacion.RESTABLECER]
     * con el mismo aviso exista o no la cuenta, para no revelar qué correos existen, y si hubo código lo publica
     * en [codigoPorNotificar].
     */
    fun solicitarCodigo() {
        val actual: EstadoRecuperacion = estadoActual()
        if (actual.procesando) return
        if (actual.correo.isBlank()) {
            erroresEnvio = setOf(ErrorCuenta.CORREO_INVALIDO)
            publicar(actual)
            return
        }
        ejecutar(
            accion = { estado: EstadoRecuperacion -> autenticacionService.solicitarRecuperacion(estado.correo) },
            aplicar = { estado: EstadoRecuperacion, codigo: String? ->
                if (codigo != null) {
                    _codigoPorNotificar.value = CodigoParaNotificar(correo = estado.correo, codigo = codigo)
                }
                limpiarValidacion()
                estado.copy(paso = PasoRecuperacion.RESTABLECER, codigoEnviado = true)
            }
        )
    }

    /** Deja [codigoPorNotificar] en null después de notificar el código publicado. */
    fun codigoNotificado() {
        _codigoPorNotificar.value = null
    }

    /** Pasa a [PasoRecuperacion.RESTABLECER] con [correo] y [codigo] ya escritos, al abrir la notificación del código. */
    fun abrirConCodigo(correo: String, codigo: String) {
        limpiarValidacion()
        publicar(EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = correo, codigo = codigo))
    }

    /**
     * Vuelve a [PasoRecuperacion.SOLICITAR] conservando el correo y limpiando el código, las contraseñas,
     * los errores y los campos tocados.
     */
    fun volverASolicitar() {
        limpiarValidacion()
        publicar(EstadoRecuperacion(correo = estadoActual().correo))
    }

    /**
     * Restablece la contraseña con [AutenticacionService.restablecerContrasena]; se ignora si ya hay una acción
     * en curso. Marca el código, la nueva contraseña y la confirmación como tocados. Exitoso limpia el formulario
     * y los campos tocados y publica true en [contrasenaRestablecida]; Invalido muestra los errores y conserva lo escrito.
     */
    fun restablecer() {
        if (estadoActual().procesando) return
        camposTocados = camposTocados + CAMPOS_RESTABLECER
        publicar(estadoActual())
        ejecutar(
            accion = { estado: EstadoRecuperacion ->
                autenticacionService.restablecerContrasena(
                    correo = estado.correo,
                    codigo = estado.codigo,
                    nueva = estado.nueva,
                    confirmacion = estado.confirmacion
                )
            },
            aplicar = { estado: EstadoRecuperacion, resultado: ResultadoCuenta ->
                when (resultado) {
                    is ResultadoCuenta.Exitoso -> {
                        limpiarValidacion()
                        _contrasenaRestablecida.value = true
                        EstadoRecuperacion()
                    }
                    is ResultadoCuenta.Invalido -> {
                        erroresEnvio = resultado.errores
                        estado
                    }
                    is ResultadoCuenta.YaConfigurado -> estado
                }
            }
        )
    }

    /** Deja [contrasenaRestablecida] en false después de navegar. */
    fun restablecimientoAtendido() {
        _contrasenaRestablecida.value = false
    }

    private fun estadoActual(): EstadoRecuperacion = _estado.value ?: EstadoRecuperacion()

    /** Olvida los campos tocados y los errores del último envío, al cambiar de paso o terminar. */
    private fun limpiarValidacion() {
        camposTocados = emptySet()
        erroresEnvio = emptySet()
    }

    /** Quita los errores del último envío que pertenecen a [campo], que se acaba de editar, y publica [nuevo]. */
    private fun cambiarCampo(campo: CampoCuenta, nuevo: EstadoRecuperacion) {
        erroresEnvio = quitarErroresDe(erroresEnvio, campo)
        publicar(nuevo)
    }

    /**
     * Publica [estado] con los errores visibles recalculados. Solo [PasoRecuperacion.RESTABLECER] valida en tiempo
     * real, con [AutenticacionService.validarContrasena]; en [PasoRecuperacion.SOLICITAR] quedan solo los del envío.
     */
    private fun publicar(estado: EstadoRecuperacion) {
        val validacion: Set<ErrorCuenta> = if (estado.paso == PasoRecuperacion.RESTABLECER) {
            autenticacionService.validarContrasena(contrasena = estado.nueva, confirmacion = estado.confirmacion)
        } else {
            emptySet()
        }
        _estado.value = estado.copy(
            errores = erroresVisibles(validacion = validacion, tocados = camposTocados, erroresEnvio = erroresEnvio)
        )
    }

    /**
     * Marca el estado como procesando y ejecuta [accion] en [dispatcher] con el estado de ese momento.
     * Al terminar, publica lo que [aplicar] calcula sobre el estado vigente. Si ya hay una acción en curso, no hace nada.
     */
    private fun <T> ejecutar(
        accion: (EstadoRecuperacion) -> T,
        aplicar: (EstadoRecuperacion, T) -> EstadoRecuperacion
    ) {
        val estado: EstadoRecuperacion = estadoActual()
        if (estado.procesando) return
        _estado.value = estado.copy(procesando = true)
        viewModelScope.launch {
            val resultado: T = withContext(dispatcher) { accion(estado) }
            publicar(aplicar(estadoActual(), resultado).copy(procesando = false))
        }
    }
}
