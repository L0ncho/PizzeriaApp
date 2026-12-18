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

/**
 * Estado del formulario de recuperación de contraseña: pedir un código y restablecer la contraseña con él.
 * No aplica reglas de negocio: genera el código y restablece a través de [AutenticacionService].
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

    /** Cambia el correo y quita su error. */
    fun cambiarCorreo(valor: String) {
        val estado: EstadoRecuperacion = estadoActual()
        _estado.value = estado.copy(correo = valor, errores = estado.errores - ErrorCuenta.CORREO_INVALIDO)
    }

    /** Cambia el código y quita su error. */
    fun cambiarCodigo(valor: String) {
        val estado: EstadoRecuperacion = estadoActual()
        _estado.value = estado.copy(codigo = valor, errores = estado.errores - ErrorCuenta.CODIGO_INVALIDO)
    }

    /** Cambia la nueva contraseña y quita su error. */
    fun cambiarNueva(valor: String) {
        val estado: EstadoRecuperacion = estadoActual()
        _estado.value = estado.copy(nueva = valor, errores = estado.errores - ErrorCuenta.CONTRASENA_DEBIL)
    }

    /** Cambia la confirmación de la nueva contraseña y quita su error. */
    fun cambiarConfirmacion(valor: String) {
        val estado: EstadoRecuperacion = estadoActual()
        _estado.value = estado.copy(confirmacion = valor, errores = estado.errores - ErrorCuenta.CONTRASENAS_DISTINTAS)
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
            _estado.value = actual.copy(errores = setOf(ErrorCuenta.CORREO_INVALIDO))
            return
        }
        ejecutar(
            accion = { estado: EstadoRecuperacion -> autenticacionService.solicitarRecuperacion(estado.correo) },
            aplicar = { estado: EstadoRecuperacion, codigo: String? ->
                if (codigo != null) {
                    _codigoPorNotificar.value = CodigoParaNotificar(correo = estado.correo, codigo = codigo)
                }
                estado.copy(paso = PasoRecuperacion.RESTABLECER, errores = emptySet(), codigoEnviado = true)
            }
        )
    }

    /** Deja [codigoPorNotificar] en null después de notificar el código publicado. */
    fun codigoNotificado() {
        _codigoPorNotificar.value = null
    }

    /** Pasa a [PasoRecuperacion.RESTABLECER] con [correo] y [codigo] ya escritos, al abrir la notificación del código. */
    fun abrirConCodigo(correo: String, codigo: String) {
        _estado.value = EstadoRecuperacion(paso = PasoRecuperacion.RESTABLECER, correo = correo, codigo = codigo)
    }

    /** Vuelve a [PasoRecuperacion.SOLICITAR] conservando el correo y limpiando el código, las contraseñas y los errores. */
    fun volverASolicitar() {
        _estado.value = EstadoRecuperacion(correo = estadoActual().correo)
    }

    /**
     * Restablece la contraseña con [AutenticacionService.restablecerContrasena]; se ignora si ya hay una acción
     * en curso. Exitoso limpia el formulario y publica true en [contrasenaRestablecida]; Invalido muestra los
     * errores y conserva lo escrito.
     */
    fun restablecer() {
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
                        _contrasenaRestablecida.value = true
                        EstadoRecuperacion()
                    }
                    is ResultadoCuenta.Invalido -> estado.copy(errores = resultado.errores)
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
            _estado.value = aplicar(estadoActual(), resultado).copy(procesando = false)
        }
    }
}
