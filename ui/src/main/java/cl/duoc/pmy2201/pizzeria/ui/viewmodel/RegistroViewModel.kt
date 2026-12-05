package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import kotlinx.coroutines.flow.combine

/**
 * Estado del formulario de Nuevo pedido: la carta con su disponibilidad y el resultado del último registro.
 *
 * No aplica reglas de negocio: valida y registra a través de [RegistroPedidoService]. Solo publica
 * [ultimoResultado]; el resumen, los pedidos, los clientes y la disponibilidad se actualizan solos,
 * aquí y en los otros ViewModels, porque salen de los repositorios que el servicio modifica.
 *
 * No bloquea el registro mientras dura la carga inicial: el formulario no es accesible hasta que termina,
 * porque mientras tanto la interfaz muestra el indicador de carga en vez de las pantallas.
 */
class RegistroViewModel(
    productoRepository: ProductoRepository,
    inventarioRepository: InventarioRepository,
    private val inventarioService: InventarioService,
    private val registroPedidoService: RegistroPedidoService
) : ViewModel() {

    private val _ultimoResultado: MutableLiveData<ResultadoSolicitud?> = MutableLiveData(null)

    /** Productos de la carta cargados correctamente. Solo emite mientras tiene un observador activo. */
    val productos: LiveData<List<Producto>> = productoRepository.productos.asLiveData()

    /**
     * Indica, para cada producto de la carta, si el inventario alcanza para preparar al menos una unidad.
     * Se publica de nuevo con [InventarioService.disponibilidad] cada vez que cambian los productos o el inventario,
     * así refleja el stock descontado por cada pedido registrado. Solo emite mientras tiene un observador activo.
     */
    val disponibilidad: LiveData<Map<Producto, Boolean>> =
        combine(productoRepository.productos, inventarioRepository.inventario) {
                productosActuales: List<Producto>, _: Map<String, Int> ->
            inventarioService.disponibilidad(productosActuales)
        }.asLiveData()

    /** Resultado del último intento de registrar un pedido, o null si aún no hay intentos. */
    val ultimoResultado: LiveData<ResultadoSolicitud?> = _ultimoResultado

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
}
