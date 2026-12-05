package cl.duoc.pmy2201.pizzeria.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.InventarioRepositoryCsv
import cl.duoc.pmy2201.pizzeria.data.LectorCsv
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepositoryCsv
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepositoryCsv
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.service.AsignacionRepartidorService
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.ClienteService
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Estado de la app: carta, errores de carga, etapa de la carga, pedidos y clientes del día, su resumen
 * y la pantalla actual.
 *
 * Los repositorios CSV leen sus archivos de forma perezosa la primera vez que se consultan. Esa lectura
 * es de entrada/salida y puede tardar, por eso se fuerza en [dispatcherCarga] (de fondo) y no bloquea
 * el hilo principal. La carga inicial pasa por las etapas de [EtapaCarga]: primero se leen los datos,
 * luego se calculan la disponibilidad y el resumen, y al final se publica todo. El registro de pedidos,
 * en cambio, trabaja solo con datos ya cargados en memoria, así que se hace directamente en el hilo principal.
 *
 * @param dispatcherCarga Dispatcher donde se cargan los repositorios; por defecto [Dispatchers.IO].
 * Se recibe por parámetro para poder reemplazarlo en las pruebas.
 * @param duracionMinimaEtapaMillis Tiempo mínimo, en milisegundos, que cada etapa de carga queda visible,
 * para que el indicador de progreso no parpadee cuando la carga es muy rápida. La espera corre en paralelo
 * con el trabajo real de la etapa, no después: si el trabajo tarda más que este mínimo, no se agrega espera.
 */
class PedidosViewModel(
    private val productoRepository: ProductoRepository,
    private val inventarioRepository: InventarioRepository,
    private val repartidorRepository: RepartidorRepository,
    private val dispatcherCarga: CoroutineDispatcher = Dispatchers.IO,
    private val duracionMinimaEtapaMillis: Long = 1000L
) : ViewModel() {

    private val clienteService: ClienteService = ClienteService(ClienteRepositoryEnMemoria())
    private val inventarioService: InventarioService = InventarioService(inventarioRepository)
    private val pedidoService: PedidoService = PedidoService(
        inventarioService = inventarioService,
        asignacionRepartidorService = AsignacionRepartidorService(repartidorRepository),
        pedidoRepository = PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)
    )
    private val registroPedidoService: RegistroPedidoService = RegistroPedidoService(
        clienteService = clienteService,
        pedidoService = pedidoService
    )

    private val _cargando: MutableLiveData<Boolean> = MutableLiveData(true)
    private val _productos: MutableLiveData<List<Producto>> = MutableLiveData(emptyList())
    private val _erroresCarga: MutableLiveData<List<String>> = MutableLiveData(emptyList())
    private val _resumen: MutableLiveData<ResumenDia> = MutableLiveData(
        ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null)
    )
    private val _pedidos: MutableLiveData<List<Pedido>> = MutableLiveData(emptyList())
    private val _ultimoResultado: MutableLiveData<ResultadoSolicitud?> = MutableLiveData(null)
    private val _disponibilidad: MutableLiveData<Map<Producto, Boolean>> = MutableLiveData(emptyMap())
    private val _etapaCarga: MutableLiveData<EtapaCarga> = MutableLiveData(EtapaCarga.CARGANDO_DATOS)
    private val _pantallaActual: MutableLiveData<Pantalla> = MutableLiveData(Pantalla.INICIO)
    private val _clientes: MutableLiveData<List<Cliente>> = MutableLiveData(emptyList())

    /**
     * true mientras la carga inicial no llega a [EtapaCarga.LISTA]; los pedidos no se registran hasta que termine.
     */
    val cargando: LiveData<Boolean> = _cargando

    /** Etapa actual de la carga inicial; parte en [EtapaCarga.CARGANDO_DATOS]. */
    val etapaCarga: LiveData<EtapaCarga> = _etapaCarga

    /**
     * Pantalla que se está mostrando; parte en [Pantalla.INICIO].
     * Se guarda aquí para que sobreviva a la rotación.
     */
    val pantallaActual: LiveData<Pantalla> = _pantallaActual

    /** Clientes registrados en el día, en orden de registro. */
    val clientes: LiveData<List<Cliente>> = _clientes

    /** Productos de la carta cargados correctamente. */
    val productos: LiveData<List<Producto>> = _productos

    /** Errores encontrados al cargar productos, inventario y repartidores. */
    val erroresCarga: LiveData<List<String>> = _erroresCarga

    /** Resumen del día: clientes, pedidos y nombre del último cliente registrado. */
    val resumen: LiveData<ResumenDia> = _resumen

    /** Pedidos registrados en el día, en orden de registro. */
    val pedidos: LiveData<List<Pedido>> = _pedidos

    /** Resultado del último intento de registrar un pedido, o null si aún no hay intentos. */
    val ultimoResultado: LiveData<ResultadoSolicitud?> = _ultimoResultado

    /**
     * Indica, para cada producto de la carta, si el inventario alcanza para preparar al menos una unidad.
     * Se calcula al terminar la carga y se recalcula después de cada intento de registro.
     */
    val disponibilidad: LiveData<Map<Producto, Boolean>> = _disponibilidad

    init {
        viewModelScope.launch {
            val carga: CargaInicial = conDuracionMinima {
                val productosCargados: List<Producto> = productoRepository.obtenerTodos()
                inventarioRepository.obtenerInventario()
                repartidorRepository.obtenerTodos()
                val errores: List<String> = productoRepository.erroresDeCarga() +
                    inventarioRepository.erroresDeCarga() +
                    repartidorRepository.erroresDeCarga()
                CargaInicial(productos = productosCargados, errores = errores)
            }

            _etapaCarga.value = EtapaCarga.GENERANDO_RESUMEN
            val resumenInicial: ResumenInicial = conDuracionMinima {
                ResumenInicial(
                    disponibilidad = calcularDisponibilidad(carga.productos),
                    resumen = registroPedidoService.resumen()
                )
            }

            _productos.value = carga.productos
            _erroresCarga.value = carga.errores
            _disponibilidad.value = resumenInicial.disponibilidad
            _resumen.value = resumenInicial.resumen
            _etapaCarga.value = EtapaCarga.LISTA
            _cargando.value = false
        }
    }

    /** Cambia la [pantallaActual] a [pantalla]. */
    fun navegarA(pantalla: Pantalla) {
        _pantallaActual.value = pantalla
    }

    /**
     * Valida solo los datos del cliente con [RegistroPedidoService.validarCliente] y retorna los campos inválidos.
     * Permite revisar al cliente antes de pasar a elegir la pizza; no registra nada.
     */
    fun validarCliente(nombre: String, telefono: String, correo: String, direccion: String): Set<CampoPedido> =
        registroPedidoService.validarCliente(nombre = nombre, telefono = telefono, correo = correo, direccion = direccion)

    /**
     * Intenta registrar el pedido de [solicitud] y publica el resultado en [ultimoResultado],
     * junto con el [resumen], los [pedidos], los [clientes] y la [disponibilidad] actualizados.
     * Un cliente nuevo aparece en [clientes] aunque su pedido no se registre.
     * No hace nada mientras [cargando] sea true, porque el inventario y los repartidores aún no están listos.
     * Se ejecuta en el hilo principal porque solo usa datos en memoria.
     */
    fun registrarPedido(solicitud: SolicitudPedido) {
        if (_cargando.value == true) return

        _ultimoResultado.value = registroPedidoService.registrar(solicitud)
        _resumen.value = registroPedidoService.resumen()
        _pedidos.value = pedidoService.pedidosDelDia().toList()
        _clientes.value = clienteService.clientesDelDia().toList()
        _disponibilidad.value = calcularDisponibilidad(_productos.value ?: emptyList())
    }

    /**
     * Ejecuta [trabajo] en [dispatcherCarga] y retorna su resultado, tardando al menos [duracionMinimaEtapaMillis].
     * La espera corre en el scope del ViewModel al mismo tiempo que el trabajo, así que solo se nota
     * cuando el trabajo termina antes del mínimo.
     */
    private suspend fun <T> conDuracionMinima(trabajo: () -> T): T = coroutineScope {
        val resultado: Deferred<T> = async(dispatcherCarga) { trabajo() }
        delay(duracionMinimaEtapaMillis)
        resultado.await()
    }

    /** Calcula con [InventarioService.puedePreparar] si cada producto de [productos] se puede preparar. */
    private fun calcularDisponibilidad(productos: List<Producto>): Map<Producto, Boolean> =
        productos.associateWith { producto: Producto -> inventarioService.puedePreparar(producto) }

    /** Datos leídos en la etapa [EtapaCarga.CARGANDO_DATOS], que luego se publican en el hilo principal. */
    private data class CargaInicial(
        val productos: List<Producto>,
        val errores: List<String>
    )

    /** Datos calculados en la etapa [EtapaCarga.GENERANDO_RESUMEN], que luego se publican en el hilo principal. */
    private data class ResumenInicial(
        val disponibilidad: Map<Producto, Boolean>,
        val resumen: ResumenDia
    )

    companion object {

        /**
         * Crea la fábrica del [PedidosViewModel] con los repositorios CSV, que leen sus archivos con [lectorCsv].
         */
        fun factory(lectorCsv: LectorCsv): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PedidosViewModel(
                    productoRepository = ProductoRepositoryCsv(lectorCsv),
                    inventarioRepository = InventarioRepositoryCsv(lectorCsv),
                    repartidorRepository = RepartidorRepositoryCsv(lectorCsv)
                )
            }
        }
    }
}
