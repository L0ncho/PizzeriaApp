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

private val ERRORES_CORREO: Set<ErrorCuenta> =
    setOf(ErrorCuenta.CORREO_INVALIDO, ErrorCuenta.CORREO_CORPORATIVO, ErrorCuenta.CORREO_EN_USO)

/**
 * Estado del formulario de creación de cuenta de cliente.
 * No aplica reglas de negocio: valida y registra a través de [AutenticacionService.registrarCliente].
 *
 * @param dispatcher Dispatcher donde se llama al servicio, porque calcular el hash de la contraseña tarda;
 * por defecto [Dispatchers.Default]. Se recibe por parámetro para poder reemplazarlo en las pruebas.
 */
class CrearCuentaViewModel(
    private val autenticacionService: AutenticacionService,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _estado: MutableLiveData<EstadoCrearCuenta> = MutableLiveData(EstadoCrearCuenta())

    /** Estado del formulario: datos escritos, errores y si está procesando. */
    val estado: LiveData<EstadoCrearCuenta> = _estado

    private val _cuentaCreada: MutableLiveData<Boolean> = MutableLiveData(false)

    /**
     * Indica si la cuenta se acaba de crear, con su sesión iniciada, y aún no se atiende.
     * Quien navega llama a [creacionAtendida] para no navegar dos veces.
     */
    val cuentaCreada: LiveData<Boolean> = _cuentaCreada

    /** Cambia el nombre y quita su error. */
    fun cambiarNombre(valor: String) {
        val estado: EstadoCrearCuenta = estadoActual()
        _estado.value = estado.copy(nombre = valor, errores = estado.errores - ErrorCuenta.NOMBRE_INVALIDO)
    }

    /** Cambia el teléfono y quita su error. */
    fun cambiarTelefono(valor: String) {
        val estado: EstadoCrearCuenta = estadoActual()
        _estado.value = estado.copy(telefono = valor, errores = estado.errores - ErrorCuenta.TELEFONO_INVALIDO)
    }

    /** Cambia el correo y quita sus errores: inválido, corporativo o en uso. */
    fun cambiarCorreo(valor: String) {
        val estado: EstadoCrearCuenta = estadoActual()
        _estado.value = estado.copy(correo = valor, errores = estado.errores - ERRORES_CORREO)
    }

    /** Cambia la dirección y quita su error. */
    fun cambiarDireccion(valor: String) {
        val estado: EstadoCrearCuenta = estadoActual()
        _estado.value = estado.copy(direccion = valor, errores = estado.errores - ErrorCuenta.DIRECCION_INVALIDA)
    }

    /** Cambia la contraseña y quita su error. */
    fun cambiarContrasena(valor: String) {
        val estado: EstadoCrearCuenta = estadoActual()
        _estado.value = estado.copy(contrasena = valor, errores = estado.errores - ErrorCuenta.CONTRASENA_DEBIL)
    }

    /** Cambia la confirmación de la contraseña y quita su error. */
    fun cambiarConfirmacion(valor: String) {
        val estado: EstadoCrearCuenta = estadoActual()
        _estado.value = estado.copy(confirmacion = valor, errores = estado.errores - ErrorCuenta.CONTRASENAS_DISTINTAS)
    }

    /**
     * Registra al cliente con [AutenticacionService.registrarCliente]; se ignora si ya hay una creación en curso.
     * Exitoso limpia el formulario y publica true en [cuentaCreada]; Invalido muestra los errores y conserva lo escrito.
     */
    fun crear() {
        ejecutar(
            accion = { estado: EstadoCrearCuenta ->
                autenticacionService.registrarCliente(
                    nombre = estado.nombre,
                    telefono = estado.telefono,
                    correo = estado.correo,
                    direccion = estado.direccion,
                    contrasena = estado.contrasena,
                    confirmacion = estado.confirmacion
                )
            },
            aplicar = { estado: EstadoCrearCuenta, resultado: ResultadoCuenta ->
                when (resultado) {
                    is ResultadoCuenta.Exitoso -> {
                        _cuentaCreada.value = true
                        EstadoCrearCuenta()
                    }
                    is ResultadoCuenta.Invalido -> estado.copy(errores = resultado.errores)
                    is ResultadoCuenta.YaConfigurado -> estado
                }
            }
        )
    }

    /** Deja [cuentaCreada] en false después de navegar. */
    fun creacionAtendida() {
        _cuentaCreada.value = false
    }

    private fun estadoActual(): EstadoCrearCuenta = _estado.value ?: EstadoCrearCuenta()

    /**
     * Marca el estado como procesando y ejecuta [accion] en [dispatcher] con el estado de ese momento.
     * Al terminar, publica lo que [aplicar] calcula sobre el estado vigente. Si ya hay una acción en curso, no hace nada.
     */
    private fun <T> ejecutar(
        accion: (EstadoCrearCuenta) -> T,
        aplicar: (EstadoCrearCuenta, T) -> EstadoCrearCuenta
    ) {
        val estado: EstadoCrearCuenta = estadoActual()
        if (estado.procesando) return
        _estado.value = estado.copy(procesando = true)
        viewModelScope.launch {
            val resultado: T = withContext(dispatcher) { accion(estado) }
            _estado.value = aplicar(estadoActual(), resultado).copy(procesando = false)
        }
    }
}
