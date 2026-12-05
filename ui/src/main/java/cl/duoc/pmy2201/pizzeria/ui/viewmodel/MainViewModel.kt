package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import cl.duoc.pmy2201.pizzeria.ui.EtapaCarga
import cl.duoc.pmy2201.pizzeria.ui.Pantalla
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla de Inicio, de la navegación y de la carga inicial de la app.
 *
 * La carga inicial pide a los repositorios que lean sus datos. Esa lectura es de entrada/salida y puede tardar,
 * por eso se hace en [dispatcherCarga] (de fondo) y no bloquea el hilo principal. Pasa por las etapas de
 * [EtapaCarga]: primero se leen los datos, luego se muestra la etapa del resumen y al final queda lista.
 *
 * El [resumen] no se calcula aquí ni se actualiza a mano: se deriva de los clientes y pedidos de los repositorios,
 * que son la única fuente de verdad. Así se actualiza solo aunque el cliente o el pedido lo registre otro ViewModel.
 *
 * @param dispatcherCarga Dispatcher donde se cargan los repositorios; por defecto [Dispatchers.IO].
 * Se recibe por parámetro para poder reemplazarlo en las pruebas.
 * @param duracionMinimaEtapaMillis Tiempo mínimo, en milisegundos, que cada etapa de carga queda visible,
 * para que el indicador de progreso no parpadee cuando la carga es muy rápida. La espera corre en paralelo
 * con el trabajo real de la etapa, no después: si el trabajo tarda más que este mínimo, no se agrega espera.
 */
class MainViewModel(
    private val productoRepository: ProductoRepository,
    private val inventarioRepository: InventarioRepository,
    private val repartidorRepository: RepartidorRepository,
    clienteRepository: ClienteRepository,
    pedidoRepository: PedidoRepository,
    private val registroPedidoService: RegistroPedidoService,
    private val dispatcherCarga: CoroutineDispatcher = Dispatchers.IO,
    private val duracionMinimaEtapaMillis: Long = 1000L
) : ViewModel() {

    private val _cargando: MutableLiveData<Boolean> = MutableLiveData(true)
    private val _etapaCarga: MutableLiveData<EtapaCarga> = MutableLiveData(EtapaCarga.CARGANDO_DATOS)
    private val _pantallaActual: MutableLiveData<Pantalla> = MutableLiveData(Pantalla.INICIO)
    private val _erroresCarga: MutableLiveData<List<String>> = MutableLiveData(emptyList())

    /** true mientras la carga inicial no llega a [EtapaCarga.LISTA]. */
    val cargando: LiveData<Boolean> = _cargando

    /** Etapa actual de la carga inicial; parte en [EtapaCarga.CARGANDO_DATOS]. */
    val etapaCarga: LiveData<EtapaCarga> = _etapaCarga

    /**
     * Pantalla que se está mostrando; parte en [Pantalla.INICIO].
     * Se guarda aquí para que sobreviva a la rotación.
     */
    val pantallaActual: LiveData<Pantalla> = _pantallaActual

    /** Errores encontrados al cargar productos, inventario y repartidores; vacío hasta terminar la carga. */
    val erroresCarga: LiveData<List<String>> = _erroresCarga

    /**
     * Resumen del día: clientes, pedidos y nombre del último cliente registrado.
     * Se publica de nuevo con [RegistroPedidoService.resumen] cada vez que cambian los clientes o los pedidos
     * de los repositorios. Como viene de un flujo, solo emite mientras tiene un observador activo.
     */
    val resumen: LiveData<ResumenDia> =
        combine(clienteRepository.clientes, pedidoRepository.pedidos) { _: List<Cliente>, _: List<Pedido> ->
            registroPedidoService.resumen()
        }.asLiveData()

    init {
        viewModelScope.launch {
            val errores: List<String> = conDuracionMinima {
                productoRepository.cargar()
                inventarioRepository.cargar()
                repartidorRepository.cargar()
                productoRepository.erroresDeCarga() +
                    inventarioRepository.erroresDeCarga() +
                    repartidorRepository.erroresDeCarga()
            }

            _etapaCarga.value = EtapaCarga.GENERANDO_RESUMEN
            conDuracionMinima { }

            _erroresCarga.value = errores
            _etapaCarga.value = EtapaCarga.LISTA
            _cargando.value = false
        }
    }

    /** Cambia la [pantallaActual] a [pantalla]. */
    fun navegarA(pantalla: Pantalla) {
        _pantallaActual.value = pantalla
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
}
