package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.service.CampoCliente
import cl.duoc.pmy2201.pizzeria.service.FiltroClientes
import cl.duoc.pmy2201.pizzeria.service.OrdenClientes

/**
 * Cliente tal como se muestra en la sección Clientes: sus datos y si es frecuente.
 * Se arma en el ViewModel porque el cliente no guarda sus pedidos; eso sale del repositorio de pedidos.
 *
 * @property cliente Cliente con sus datos vigentes.
 * @property frecuente Indica si tiene más de un pedido.
 */
data class ClienteEnVista(
    val cliente: Cliente,
    val frecuente: Boolean
)

/** Aviso pendiente de mostrar tras guardar o eliminar un cliente. */
sealed class AvisoClientes {

    /** El cliente se creó o editó. */
    object Guardado : AvisoClientes()

    /** El cliente se eliminó. */
    object Eliminado : AvisoClientes()

    /** El cliente no se eliminó porque tiene pedidos en curso. */
    object ConPedidosEnCurso : AvisoClientes()

    /** El cliente no se guardó porque ya existe otro igual. */
    object Duplicado : AvisoClientes()
}

/**
 * Estado de la sección Clientes, tal como lo muestra la vista. Lo crea y reemplaza [ClientesViewModel].
 *
 * @property busqueda Texto buscado en el nombre o el teléfono.
 * @property filtro Filtro de la lista.
 * @property orden Orden de la lista.
 * @property clientes Clientes que cumplen la búsqueda y el filtro, en el orden elegido.
 * @property formularioAbierto Indica si el formulario de cliente está visible.
 * @property editando Cliente que se está editando, o null si el formulario es para uno nuevo.
 * @property nombre Nombre escrito en el formulario.
 * @property telefono Teléfono escrito en el formulario.
 * @property correo Correo escrito en el formulario; no se puede cambiar si el cliente editado ya tiene correo
 * (ver [correoEditable]).
 * @property direccion Dirección escrita en el formulario.
 * @property preferencias Preferencias escritas en el formulario.
 * @property camposConError Campos que deben mostrar su error.
 * @property aviso Aviso pendiente de mostrar, o null si no hay.
 * @property clienteAEliminar Cliente cuya eliminación espera confirmación, o null si no hay.
 */
data class EstadoClientes(
    val busqueda: String = "",
    val filtro: FiltroClientes = FiltroClientes.TODOS,
    val orden: OrdenClientes = OrdenClientes.NOMBRE,
    val clientes: List<ClienteEnVista> = emptyList(),
    val formularioAbierto: Boolean = false,
    val editando: Cliente? = null,
    val nombre: String = "",
    val telefono: String = "",
    val correo: String = "",
    val direccion: String = "",
    val preferencias: String = "",
    val camposConError: Set<CampoCliente> = emptySet(),
    val aviso: AvisoClientes? = null,
    val clienteAEliminar: Cliente? = null
) {

    /** Indica si el correo del formulario se puede escribir: al crear un cliente o al editar uno sin correo. */
    val correoEditable: Boolean
        get() = editando?.correo == null
}
