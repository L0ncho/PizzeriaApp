package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.service.CargaDatosService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Estado de Inicio: la carga inicial por las etapas de [EtapaCarga] (delegada a [CargaDatosService]),
 * sus errores y el resumen del día. El [resumen] sale de los repositorios, así que se actualiza solo
 * aunque el cliente o el pedido los registre otro ViewModel.
 *
 * @param dispatcherCarga Dispatcher de la lectura de los CSV; se recibe por parámetro para las pruebas.
 * @param duracionMinimaEtapaMillis Tiempo mínimo que queda visible cada etapa, para que el indicador no parpadee.
 * La espera corre en paralelo con el trabajo: si el trabajo tarda más, no se agrega espera.
 */
class MainViewModel(
    private val cargaDatosService: CargaDatosService,
    clienteRepository: ClienteRepository,
    pedidoRepository: PedidoRepository,
    private val registroPedidoService: RegistroPedidoService,
    private val dispatcherCarga: CoroutineDispatcher = Dispatchers.IO,
    private val duracionMinimaEtapaMillis: Long = 1000L
) : ViewModel() {

    private val _etapaCarga: MutableLiveData<EtapaCarga> = MutableLiveData(EtapaCarga.CARGANDO_DATOS)
    private val _erroresCarga: MutableLiveData<List<String>> = MutableLiveData(emptyList())

    /** Etapa actual de la carga inicial; parte en [EtapaCarga.CARGANDO_DATOS] y termina en [EtapaCarga.LISTA]. */
    val etapaCarga: LiveData<EtapaCarga> = _etapaCarga

    /** Errores encontrados al cargar productos, inventario y repartidores; vacío hasta terminar la carga. */
    val erroresCarga: LiveData<List<String>> = _erroresCarga

    /**
     * Resumen del día (clientes, pedidos y último cliente), recalculado con [RegistroPedidoService.resumen]
     * cada vez que cambian los clientes o los pedidos.
     */
    val resumen: LiveData<ResumenDia> =
        combine(clienteRepository.clientes, pedidoRepository.pedidos) { _: List<Cliente>, _: List<Pedido> ->
            registroPedidoService.resumen()
        }.asLiveData()

    init {
        viewModelScope.launch {
            val errores: List<String> = conDuracionMinima { cargaDatosService.cargar() }

            _etapaCarga.value = EtapaCarga.GENERANDO_RESUMEN
            conDuracionMinima { }

            _erroresCarga.value = errores
            _etapaCarga.value = EtapaCarga.LISTA
        }
    }

    /** Ejecuta [trabajo] en [dispatcherCarga] y retorna su resultado, tardando al menos [duracionMinimaEtapaMillis]. */
    private suspend fun <T> conDuracionMinima(trabajo: () -> T): T = coroutineScope {
        val resultado: Deferred<T> = async(dispatcherCarga) { trabajo() }
        delay(duracionMinimaEtapaMillis)
        resultado.await()
    }
}
