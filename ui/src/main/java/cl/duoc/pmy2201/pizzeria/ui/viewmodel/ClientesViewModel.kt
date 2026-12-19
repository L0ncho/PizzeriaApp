package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.service.CampoCliente
import cl.duoc.pmy2201.pizzeria.service.DatosCliente
import cl.duoc.pmy2201.pizzeria.service.FiltroClientes
import cl.duoc.pmy2201.pizzeria.service.GestionClientesService
import cl.duoc.pmy2201.pizzeria.service.OrdenClientes
import cl.duoc.pmy2201.pizzeria.service.ResultadoCliente
import cl.duoc.pmy2201.pizzeria.service.ResultadoEliminacion
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Estado de la sección Clientes: lista con búsqueda, filtro y orden, formulario para crear o editar,
 * y eliminación con confirmación.
 *
 * No aplica reglas de negocio: valida, guarda, elimina y lista a través de [GestionClientesService].
 * La lista se recalcula cada vez que cambian los clientes o los pedidos de los repositorios, y también al
 * cambiar la búsqueda, el filtro o el orden.
 *
 * Errores del formulario: un campo muestra su error si está tocado (perdió el foco o se intentó guardar)
 * y su valor es inválido; al corregirlo, el error se quita.
 */
class ClientesViewModel(
    private val gestionClientesService: GestionClientesService,
    clienteRepository: ClienteRepository,
    pedidoRepository: PedidoRepository
) : ViewModel() {

    private val _estado: MutableLiveData<EstadoClientes> = MutableLiveData(EstadoClientes())

    /** Estado de la sección: lista, formulario, aviso y cliente por eliminar. */
    val estado: LiveData<EstadoClientes> = _estado

    /** Campos del formulario que ya perdieron el foco o se revisaron con [guardar]. */
    private var camposTocados: Set<CampoCliente> = emptySet()

    init {
        viewModelScope.launch {
            combine(clienteRepository.clientes, pedidoRepository.pedidos) { _: List<Cliente>, _: List<Pedido> -> }
                .collect { publicar(conLista(estadoActual())) }
        }
    }

    /** Cambia el texto buscado y recalcula la lista. */
    fun cambiarBusqueda(valor: String) {
        publicar(conLista(estadoActual().copy(busqueda = valor)))
    }

    /** Cambia el filtro y recalcula la lista. */
    fun cambiarFiltro(filtro: FiltroClientes) {
        publicar(conLista(estadoActual().copy(filtro = filtro)))
    }

    /** Cambia el orden y recalcula la lista. */
    fun cambiarOrden(orden: OrdenClientes) {
        publicar(conLista(estadoActual().copy(orden = orden)))
    }

    /** Abre el formulario vacío para crear un cliente. */
    fun nuevoCliente() {
        camposTocados = emptySet()
        publicar(sinFormulario(estadoActual()).copy(formularioAbierto = true))
    }

    /**
     * Abre el formulario con los datos de [cliente] para editarlo. Si ya tiene correo, no se puede cambiar;
     * si no tiene, se le puede agregar (ver [EstadoClientes.correoEditable]).
     */
    fun editar(cliente: Cliente) {
        camposTocados = emptySet()
        publicar(
            estadoActual().copy(
                formularioAbierto = true,
                editando = cliente,
                nombre = cliente.nombre,
                telefono = cliente.telefono,
                correo = cliente.correo.orEmpty(),
                direccion = cliente.direccion,
                preferencias = cliente.preferencias
            )
        )
    }

    /**
     * Cambia el valor de [campo] en el formulario. El correo se ignora si el cliente editado ya tiene correo
     * (ver [EstadoClientes.correoEditable]).
     */
    fun cambiarCampo(campo: CampoCliente, valor: String) {
        val estado: EstadoClientes = estadoActual()
        val nuevo: EstadoClientes = when (campo) {
            CampoCliente.NOMBRE -> estado.copy(nombre = valor)
            CampoCliente.TELEFONO -> estado.copy(telefono = valor)
            CampoCliente.CORREO -> if (!estado.correoEditable) return else estado.copy(correo = valor)
            CampoCliente.DIRECCION -> estado.copy(direccion = valor)
        }
        publicar(nuevo)
    }

    /** Cambia las preferencias del formulario. */
    fun cambiarPreferencias(valor: String) {
        publicar(estadoActual().copy(preferencias = valor))
    }

    /** Marca [campo] como tocado: desde ahora muestra su error mientras su valor sea inválido. */
    fun marcarTocado(campo: CampoCliente) {
        camposTocados = camposTocados + campo
        publicar(estadoActual())
    }

    /**
     * Marca todos los campos como tocados y crea o edita el cliente según [EstadoClientes.editando].
     * Guardado cierra el formulario con [AvisoClientes.Guardado]; Invalido muestra los errores;
     * Duplicado mantiene el formulario con [AvisoClientes.Duplicado].
     */
    fun guardar() {
        camposTocados = CampoCliente.entries.toSet()
        val estado: EstadoClientes = estadoActual()
        val datos: DatosCliente = datosDe(estado)
        val anterior: Cliente? = estado.editando
        val resultado: ResultadoCliente =
            if (anterior != null) gestionClientesService.editar(anterior = anterior, datos = datos)
            else gestionClientesService.crear(datos)

        val nuevo: EstadoClientes = when (resultado) {
            is ResultadoCliente.Guardado -> {
                camposTocados = emptySet()
                sinFormulario(conLista(estado)).copy(aviso = AvisoClientes.Guardado)
            }
            is ResultadoCliente.Invalido -> estado
            ResultadoCliente.Duplicado -> estado.copy(aviso = AvisoClientes.Duplicado)
        }
        publicar(nuevo)
    }

    /** Cierra el formulario sin guardar y limpia sus datos. */
    fun cancelarFormulario() {
        camposTocados = emptySet()
        publicar(sinFormulario(estadoActual()))
    }

    /** Pide confirmar la eliminación de [cliente]. */
    fun pedirEliminar(cliente: Cliente) {
        publicar(estadoActual().copy(clienteAEliminar = cliente))
    }

    /** Descarta la eliminación pendiente. */
    fun cancelarEliminar() {
        publicar(estadoActual().copy(clienteAEliminar = null))
    }

    /**
     * Elimina el cliente pendiente de confirmación con [GestionClientesService.eliminar] y publica
     * [AvisoClientes.Eliminado] o [AvisoClientes.ConPedidosEnCurso]. Sin cliente pendiente no hace nada.
     */
    fun confirmarEliminar() {
        val estado: EstadoClientes = estadoActual()
        val cliente: Cliente = estado.clienteAEliminar ?: return
        val aviso: AvisoClientes = when (gestionClientesService.eliminar(cliente)) {
            ResultadoEliminacion.Eliminado -> AvisoClientes.Eliminado
            ResultadoEliminacion.ConPedidosEnCurso -> AvisoClientes.ConPedidosEnCurso
        }
        publicar(conLista(estado).copy(clienteAEliminar = null, aviso = aviso))
    }

    /** Deja [EstadoClientes.aviso] en null después de que la vista lo mostró, para no repetirlo. */
    fun avisoMostrado() {
        publicar(estadoActual().copy(aviso = null))
    }

    private fun estadoActual(): EstadoClientes = _estado.value ?: EstadoClientes()

    private fun datosDe(estado: EstadoClientes): DatosCliente = DatosCliente(
        nombre = estado.nombre,
        telefono = estado.telefono,
        correo = estado.correo,
        direccion = estado.direccion,
        preferencias = estado.preferencias
    )

    /** Retorna [estado] con el formulario cerrado y vacío. */
    private fun sinFormulario(estado: EstadoClientes): EstadoClientes = estado.copy(
        formularioAbierto = false,
        editando = null,
        nombre = "",
        telefono = "",
        correo = "",
        direccion = "",
        preferencias = ""
    )

    /** Retorna [estado] con la lista recalculada según su búsqueda, filtro y orden. */
    private fun conLista(estado: EstadoClientes): EstadoClientes = estado.copy(
        clientes = gestionClientesService.listar(
            busqueda = estado.busqueda,
            filtro = estado.filtro,
            orden = estado.orden
        ).map { cliente: Cliente ->
            ClienteEnVista(cliente = cliente, frecuente = gestionClientesService.esFrecuente(cliente))
        }
    )

    /** Publica [estado] con los campos con error recalculados. */
    private fun publicar(estado: EstadoClientes) {
        val invalidos: Set<CampoCliente> = gestionClientesService.validar(datosDe(estado))
        _estado.value = estado.copy(camposConError = camposTocados intersect invalidos)
    }
}
