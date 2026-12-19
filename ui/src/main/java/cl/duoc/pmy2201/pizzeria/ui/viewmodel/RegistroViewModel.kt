package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private val CAMPOS_CLIENTE: Set<CampoPedido> =
    setOf(CampoPedido.NOMBRE, CampoPedido.TELEFONO, CampoPedido.CORREO, CampoPedido.DIRECCION)
private val CAMPOS_PIZZAS: Set<CampoPedido> = setOf(CampoPedido.PRODUCTO, CampoPedido.CANTIDAD)

/**
 * Estado del formulario de Nuevo pedido: la carta con su disponibilidad, lo escrito en el formulario
 * ([estadoFormulario]) y el resultado del último registro.
 *
 * No aplica reglas de negocio: valida y registra a través de [RegistroPedidoService]. El resumen, los pedidos,
 * los clientes y la disponibilidad se actualizan solos, aquí y en los otros ViewModels, porque salen de los
 * repositorios que el servicio modifica.
 *
 * Errores del formulario: un campo tiene error si está tocado y su valor es inválido, o si vino en un
 * [ResultadoSolicitud.DatosInvalidos] y no se ha editado desde el último envío. Los campos tocados y editados
 * son internos; la vista recibe solo [EstadoFormulario.camposConError].
 *
 * No bloquea el registro mientras dura la carga inicial: el formulario no es accesible hasta que termina,
 * porque mientras tanto la interfaz muestra el indicador de carga en vez de las pantallas.
 */
class RegistroViewModel(
    private val productoRepository: ProductoRepository,
    private val inventarioService: InventarioService,
    private val registroPedidoService: RegistroPedidoService
) : ViewModel() {

    private val _ultimoResultado: MutableLiveData<ResultadoSolicitud?> = MutableLiveData(null)

    private val _estadoFormulario: MutableLiveData<EstadoFormulario> = MutableLiveData(EstadoFormulario())

    private val flujoDisponibilidad: Flow<Map<Producto, Boolean>> =
        inventarioService.disponibilidadEnVivo(productoRepository.productos)

    /** Campos del cliente que ya perdieron el foco o se revisaron con [continuar]. */
    private var camposTocados: Set<CampoPedido> = emptySet()

    /** Campos editados desde el último envío; sus errores de [ResultadoSolicitud.DatosInvalidos] ya no se muestran. */
    private var camposEditados: Set<CampoPedido> = emptySet()

    /** Productos de la carta cargados correctamente. Solo emite mientras tiene un observador activo. */
    val productos: LiveData<List<Producto>> = productoRepository.productos.asLiveData()

    /**
     * Indica, para cada producto de la carta, si el inventario alcanza para preparar al menos una unidad.
     * Se publica de nuevo con [InventarioService.disponibilidadEnVivo] cada vez que cambian los productos o el inventario,
     * así refleja el stock descontado por cada pedido registrado. Solo emite mientras tiene un observador activo.
     */
    val disponibilidad: LiveData<Map<Producto, Boolean>> = flujoDisponibilidad.asLiveData()

    /** Resultado del último intento de registrar un pedido, o null si aún no hay intentos. */
    val ultimoResultado: LiveData<ResultadoSolicitud?> = _ultimoResultado

    /** Estado del formulario de Nuevo pedido: paso, datos, pizzas elegidas, tamaño, notas y campos con error. */
    val estadoFormulario: LiveData<EstadoFormulario> = _estadoFormulario

    init {
        // Si una pizza elegida deja de estar disponible, se quita su cantidad. Un mapa vacío significa que
        // la disponibilidad aún no se conoce, y entonces no se descarta nada.
        viewModelScope.launch {
            flujoDisponibilidad.collect { disponibilidadActual: Map<Producto, Boolean> ->
                if (disponibilidadActual.isNotEmpty()) {
                    val estado: EstadoFormulario = estadoActual()
                    val vigentes: Map<Producto, Int> = estado.cantidades.filterKeys { producto: Producto ->
                        disponibilidadActual[producto] == true
                    }
                    if (vigentes != estado.cantidades) publicar(estado.copy(cantidades = vigentes))
                }
            }
        }
    }

    /**
     * Valida solo los datos del cliente con [RegistroPedidoService.validarCliente] y retorna los campos inválidos.
     * Permite revisar al cliente antes de pasar a elegir la pizza; no registra nada.
     */
    fun validarCliente(nombre: String, telefono: String, correo: String, direccion: String): Set<CampoPedido> =
        registroPedidoService.validarCliente(nombre = nombre, telefono = telefono, correo = correo, direccion = direccion)

    /**
     * Intenta registrar el pedido de [solicitud] con [RegistroPedidoService.registrar] y publica el resultado
     * en [ultimoResultado]. Un cliente nuevo queda registrado aunque su pedido no se registre.
     */
    fun registrarPedido(solicitud: SolicitudPedido) {
        _ultimoResultado.value = registroPedidoService.registrar(solicitud)
    }

    /**
     * Cambia el dato del cliente indicado por [campo] y lo marca como editado.
     * [CampoPedido.PRODUCTO] y [CampoPedido.CANTIDAD] no son datos del cliente y se ignoran.
     */
    fun cambiarDatoCliente(campo: CampoPedido, valor: String) {
        val estado: EstadoFormulario = estadoActual()
        val nuevo: EstadoFormulario = when (campo) {
            CampoPedido.NOMBRE -> estado.copy(nombre = valor)
            CampoPedido.TELEFONO -> estado.copy(telefono = valor)
            CampoPedido.CORREO -> estado.copy(correo = valor)
            CampoPedido.DIRECCION -> estado.copy(direccion = valor)
            CampoPedido.PRODUCTO, CampoPedido.CANTIDAD -> return
        }
        camposEditados = camposEditados + campo
        publicar(nuevo)
    }

    /** Marca [campo] como tocado: desde ahora muestra su error mientras su valor sea inválido. */
    fun marcarTocado(campo: CampoPedido) {
        camposTocados = camposTocados + campo
        publicar(estadoActual())
    }

    /** Marca tocados todos los datos del cliente y pasa a elegir las pizzas solo si son válidos. */
    fun continuar() {
        camposTocados = camposTocados + CAMPOS_CLIENTE
        val estado: EstadoFormulario = estadoActual()
        val validos: Boolean = invalidosCliente(estado).isEmpty()
        publicar(if (validos) estado.copy(paso = PasoFormulario.ELEGIR_PIZZAS) else estado)
    }

    /** Vuelve al paso de datos del cliente sin borrar nada. */
    fun volverADatosCliente() {
        publicar(estadoActual().copy(paso = PasoFormulario.DATOS_CLIENTE))
    }

    /**
     * Fija la [cantidad] de [producto]; con 0 o menos lo quita del pedido.
     * Marca las pizzas y la cantidad como editadas.
     */
    fun cambiarCantidad(producto: Producto, cantidad: Int) {
        val estado: EstadoFormulario = estadoActual()
        val cantidades: Map<Producto, Int> =
            if (cantidad <= 0) estado.cantidades - producto else estado.cantidades + (producto to cantidad)
        camposEditados = camposEditados + CAMPOS_PIZZAS
        publicar(estado.copy(cantidades = cantidades))
    }

    /** Cambia el tamaño de todas las pizzas del pedido. */
    fun cambiarTamano(tamano: TamanoPizza) {
        publicar(estadoActual().copy(tamano = tamano))
    }

    /** Cambia las notas del pedido. */
    fun cambiarNotas(valor: String) {
        publicar(estadoActual().copy(notas = valor))
    }

    /**
     * Registra el pedido del formulario con [RegistroPedidoService.registrar] y publica el resultado en [ultimoResultado].
     * Registrado limpia el formulario y vuelve a los datos del cliente; DatosInvalidos con algún dato del cliente
     * vuelve a ese paso; SinStock y SinCapacidad mantienen el paso y los datos.
     */
    fun registrar() {
        val estado: EstadoFormulario = estadoActual()
        val solicitud: SolicitudPedido = SolicitudPedido(
            nombre = estado.nombre,
            telefono = estado.telefono,
            correo = estado.correo,
            direccion = estado.direccion,
            cantidades = productoRepository.productos.value
                .associateWith { producto: Producto -> estado.cantidades[producto] ?: 0 }
                .filterValues { cantidad: Int -> cantidad > 0 },
            notas = estado.notas,
            tamano = estado.tamano
        )
        camposEditados = emptySet()
        registrarPedido(solicitud)
        val resultado: ResultadoSolicitud = checkNotNull(_ultimoResultado.value)

        val nuevo: EstadoFormulario = when (resultado) {
            is ResultadoSolicitud.Registrado -> {
                camposTocados = emptySet()
                EstadoFormulario()
            }
            is ResultadoSolicitud.DatosInvalidos ->
                if (resultado.campos.any { campo: CampoPedido -> campo in CAMPOS_CLIENTE }) {
                    estado.copy(paso = PasoFormulario.DATOS_CLIENTE)
                } else {
                    estado
                }
            is ResultadoSolicitud.SinStock, is ResultadoSolicitud.SinCapacidad -> estado
        }
        publicar(nuevo)
    }

    private fun estadoActual(): EstadoFormulario = _estadoFormulario.value ?: EstadoFormulario()

    private fun invalidosCliente(estado: EstadoFormulario): Set<CampoPedido> = validarCliente(
        nombre = estado.nombre,
        telefono = estado.telefono,
        correo = estado.correo,
        direccion = estado.direccion
    )

    /** Publica [estado] con el total de pizzas y los campos con error recalculados. */
    private fun publicar(estado: EstadoFormulario) {
        val camposResultado: Set<CampoPedido> =
            (_ultimoResultado.value as? ResultadoSolicitud.DatosInvalidos)?.campos ?: emptySet()
        val camposConError: Set<CampoPedido> =
            (camposTocados intersect invalidosCliente(estado)) + (camposResultado - camposEditados)
        _estadoFormulario.value = estado.copy(
            totalPizzas = estado.cantidades.values.sum(),
            camposConError = camposConError
        )
    }
}
