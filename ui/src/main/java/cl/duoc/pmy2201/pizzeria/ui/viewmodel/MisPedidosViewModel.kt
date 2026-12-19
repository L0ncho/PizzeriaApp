package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.SesionRepository
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla "Mis pedidos" del cliente: sus pedidos en curso y los anteriores (entregados y cancelados),
 * del más reciente al más antiguo. Los pedidos del correo de la sesión los busca [PedidoService.pedidosDelCorreo];
 * las listas se recalculan cada vez que cambian los pedidos del repositorio, así se ven los avances en vivo.
 */
class MisPedidosViewModel(
    private val pedidoService: PedidoService,
    pedidoRepository: PedidoRepository,
    private val sesionRepository: SesionRepository
) : ViewModel() {

    private val _enCurso: MutableLiveData<List<Pedido>> = MutableLiveData(emptyList())

    /** Pedidos del cliente que todavía no terminan (ver [cl.duoc.pmy2201.pizzeria.model.EstadoPedido.enCurso]). */
    val enCurso: LiveData<List<Pedido>> = _enCurso

    private val _anteriores: MutableLiveData<List<Pedido>> = MutableLiveData(emptyList())

    /** Pedidos del cliente ya entregados o cancelados. */
    val anteriores: LiveData<List<Pedido>> = _anteriores

    init {
        viewModelScope.launch {
            pedidoRepository.pedidos.collect { _: List<Pedido> -> recalcular() }
        }
    }

    /** Publica en [enCurso] y [anteriores] los pedidos del correo de la sesión; sin sesión, ambas listas quedan vacías. */
    private fun recalcular() {
        val correo: String? = sesionRepository.sesion.value?.correo
        val pedidos: List<Pedido> = correo?.let { correoSesion: String -> pedidoService.pedidosDelCorreo(correoSesion) }
            ?: emptyList()
        val (enCurso: List<Pedido>, anteriores: List<Pedido>) = pedidos.partition { pedido: Pedido ->
            pedido.estado.enCurso
        }
        _enCurso.value = enCurso
        _anteriores.value = anteriores
    }
}
