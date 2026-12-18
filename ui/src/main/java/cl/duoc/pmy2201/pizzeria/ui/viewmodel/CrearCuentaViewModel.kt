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

private val CAMPOS_CREAR_CUENTA: Set<CampoCuenta> = setOf(
    CampoCuenta.NOMBRE,
    CampoCuenta.TELEFONO,
    CampoCuenta.CORREO,
    CampoCuenta.DIRECCION,
    CampoCuenta.CONTRASENA,
    CampoCuenta.CONFIRMACION
)

/**
 * Estado del formulario de creación de cuenta de cliente.
 * No aplica reglas de negocio: valida y registra a través de [AutenticacionService].
 *
 * Los errores se muestran en tiempo real, como en el formulario de pedido: los de
 * [AutenticacionService.validarDatosCliente] de los campos tocados, más los del último envío (por ejemplo
 * [ErrorCuenta.CORREO_EN_USO]) hasta que se edite su campo.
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

    /** Campos que ya perdieron el foco o se revisaron con [crear]. */
    private var camposTocados: Set<CampoCuenta> = emptySet()

    /** Errores del último envío que aún no se corrigen editando su campo. */
    private var erroresEnvio: Set<ErrorCuenta> = emptySet()

    /** Cambia el nombre y recalcula los errores. */
    fun cambiarNombre(valor: String) {
        cambiarCampo(CampoCuenta.NOMBRE, estadoActual().copy(nombre = valor))
    }

    /** Cambia el teléfono y recalcula los errores. */
    fun cambiarTelefono(valor: String) {
        cambiarCampo(CampoCuenta.TELEFONO, estadoActual().copy(telefono = valor))
    }

    /** Cambia el correo y recalcula los errores; quita los del último envío, como el de correo en uso. */
    fun cambiarCorreo(valor: String) {
        cambiarCampo(CampoCuenta.CORREO, estadoActual().copy(correo = valor))
    }

    /** Cambia la dirección y recalcula los errores. */
    fun cambiarDireccion(valor: String) {
        cambiarCampo(CampoCuenta.DIRECCION, estadoActual().copy(direccion = valor))
    }

    /** Cambia la contraseña y recalcula los errores. */
    fun cambiarContrasena(valor: String) {
        cambiarCampo(CampoCuenta.CONTRASENA, estadoActual().copy(contrasena = valor))
    }

    /** Cambia la confirmación de la contraseña y recalcula los errores. */
    fun cambiarConfirmacion(valor: String) {
        cambiarCampo(CampoCuenta.CONFIRMACION, estadoActual().copy(confirmacion = valor))
    }

    /** Marca [campo] como tocado: desde ahora muestra su error mientras su valor sea inválido. */
    fun marcarTocado(campo: CampoCuenta) {
        camposTocados = camposTocados + campo
        publicar(estadoActual())
    }

    /**
     * Registra al cliente con [AutenticacionService.registrarCliente]; se ignora si ya hay una creación en curso.
     * Marca todos los campos como tocados. Exitoso limpia el formulario y los campos tocados y publica true en
     * [cuentaCreada]; Invalido muestra los errores y conserva lo escrito.
     */
    fun crear() {
        if (estadoActual().procesando) return
        camposTocados = CAMPOS_CREAR_CUENTA
        publicar(estadoActual())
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
                        camposTocados = emptySet()
                        erroresEnvio = emptySet()
                        _cuentaCreada.value = true
                        EstadoCrearCuenta()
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

    /** Deja [cuentaCreada] en false después de navegar. */
    fun creacionAtendida() {
        _cuentaCreada.value = false
    }

    private fun estadoActual(): EstadoCrearCuenta = _estado.value ?: EstadoCrearCuenta()

    /** Quita los errores del último envío que pertenecen a [campo], que se acaba de editar, y publica [nuevo]. */
    private fun cambiarCampo(campo: CampoCuenta, nuevo: EstadoCrearCuenta) {
        erroresEnvio = quitarErroresDe(erroresEnvio, campo)
        publicar(nuevo)
    }

    /** Publica [estado] con los errores visibles recalculados con [AutenticacionService.validarDatosCliente]. */
    private fun publicar(estado: EstadoCrearCuenta) {
        val validacion: Set<ErrorCuenta> = autenticacionService.validarDatosCliente(
            nombre = estado.nombre,
            telefono = estado.telefono,
            correo = estado.correo,
            direccion = estado.direccion,
            contrasena = estado.contrasena,
            confirmacion = estado.confirmacion
        )
        _estado.value = estado.copy(
            errores = erroresVisibles(validacion = validacion, tocados = camposTocados, erroresEnvio = erroresEnvio)
        )
    }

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
            publicar(aplicar(estadoActual(), resultado).copy(procesando = false))
        }
    }
}
