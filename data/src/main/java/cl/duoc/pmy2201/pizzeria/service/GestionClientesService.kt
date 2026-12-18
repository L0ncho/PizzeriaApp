package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.util.esCorreoValido
import cl.duoc.pmy2201.pizzeria.util.esDireccionValida
import cl.duoc.pmy2201.pizzeria.util.esNombreValido
import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono

/**
 * Crea, edita, elimina y lista clientes. No guarda datos propios: los lee y los cambia a través de
 * [clienteRepository] y [pedidoRepository].
 */
class GestionClientesService(
    private val clienteRepository: ClienteRepository,
    private val pedidoRepository: PedidoRepository
) {

    /**
     * Valida [datos] con las mismas reglas que el registro de pedidos y retorna los campos inválidos,
     * o un conjunto vacío si todos son válidos. El correo vacío o en blanco se considera "sin correo" y es válido.
     */
    fun validar(datos: DatosCliente): Set<CampoCliente> {
        val correo: String = datos.correo.trim()
        return buildSet {
            if (!esNombreValido(datos.nombre)) add(CampoCliente.NOMBRE)
            if (normalizarTelefono(datos.telefono) == null) add(CampoCliente.TELEFONO)
            if (correo.isNotEmpty() && !esCorreoValido(correo)) add(CampoCliente.CORREO)
            if (!esDireccionValida(datos.direccion)) add(CampoCliente.DIRECCION)
        }
    }

    /**
     * Crea un cliente con [datos]: [ResultadoCliente.Invalido] si algún campo no es válido,
     * [ResultadoCliente.Duplicado] si ya existe un cliente igual, o [ResultadoCliente.Guardado] con el cliente nuevo.
     */
    fun crear(datos: DatosCliente): ResultadoCliente {
        val campos: Set<CampoCliente> = validar(datos)
        val telefono: String? = normalizarTelefono(datos.telefono)
        if (campos.isNotEmpty() || telefono == null) return ResultadoCliente.Invalido(campos = campos)

        val nuevo: Cliente = construir(datos = datos, telefono = telefono)
        return if (clienteRepository.agregar(nuevo)) ResultadoCliente.Guardado(cliente = nuevo) else ResultadoCliente.Duplicado
    }

    /**
     * Edita [anterior] con [datos], igual que [crear], pero conserva el correo de [anterior] (el de [datos] se ignora).
     * Retorna [ResultadoCliente.Duplicado] si queda igual a otro cliente distinto de [anterior].
     * Al guardar, sus pedidos pasan al cliente editado para que sigan siendo suyos.
     */
    fun editar(anterior: Cliente, datos: DatosCliente): ResultadoCliente {
        val datosConCorreo: DatosCliente = datos.copy(correo = anterior.correo.orEmpty())
        val campos: Set<CampoCliente> = validar(datosConCorreo)
        val telefono: String? = normalizarTelefono(datosConCorreo.telefono)
        if (campos.isNotEmpty() || telefono == null) return ResultadoCliente.Invalido(campos = campos)

        val nuevo: Cliente = construir(datos = datosConCorreo, telefono = telefono)
        val duplicado: Boolean = clienteRepository.clientes.value.any { cliente: Cliente ->
            cliente != anterior && cliente == nuevo
        }
        if (duplicado) return ResultadoCliente.Duplicado

        val pedidos: List<Pedido> = pedidosDe(anterior)
        clienteRepository.reemplazar(anterior = anterior, nuevo = nuevo)
        pedidos.forEach { pedido: Pedido -> pedidoRepository.reemplazar(pedido.copiar(cliente = nuevo)) }
        return ResultadoCliente.Guardado(cliente = nuevo)
    }

    /**
     * Elimina a [cliente]: [ResultadoEliminacion.ConPedidosEnCurso] si tiene algún pedido Recepcionado,
     * En preparación o En camino; si no, [ResultadoEliminacion.Eliminado]. Sus pedidos terminados se conservan.
     */
    fun eliminar(cliente: Cliente): ResultadoEliminacion {
        val conPedidosEnCurso: Boolean = pedidosDe(cliente).any { pedido: Pedido -> pedido.estado in ESTADOS_EN_CURSO }
        if (conPedidosEnCurso) return ResultadoEliminacion.ConPedidosEnCurso

        clienteRepository.eliminar(cliente)
        return ResultadoEliminacion.Eliminado
    }

    /** Retorna los pedidos de [cliente] (==), en orden de registro. */
    fun pedidosDe(cliente: Cliente): List<Pedido> =
        pedidoRepository.pedidos.value.filter { pedido: Pedido -> pedido.cliente == cliente }

    /** Indica si [cliente] tiene más de un pedido, contando también los cancelados. */
    fun esFrecuente(cliente: Cliente): Boolean = pedidosDe(cliente).size > 1

    /**
     * Retorna los clientes cuyo nombre o teléfono contienen [busqueda] (sin distinguir mayúsculas ni espacios),
     * con el [filtro] y el [orden] indicados. Una búsqueda vacía incluye a todos.
     */
    fun listar(busqueda: String, filtro: FiltroClientes, orden: OrdenClientes): List<Cliente> {
        val buscado: String = normalizarBusqueda(busqueda)
        val encontrados: List<Cliente> = clienteRepository.clientes.value.filter { cliente: Cliente ->
            val coincide: Boolean = buscado.isEmpty() ||
                normalizarBusqueda(cliente.nombre).contains(buscado) ||
                normalizarBusqueda(cliente.telefono).contains(buscado)
            val pasaFiltro: Boolean = filtro == FiltroClientes.TODOS || esFrecuente(cliente)
            coincide && pasaFiltro
        }
        return when (orden) {
            OrdenClientes.NOMBRE -> encontrados.sortedBy { cliente: Cliente -> cliente.nombre.trim().lowercase() }
            OrdenClientes.RECIENTES -> encontrados.reversed()
        }
    }

    /** Crea el cliente con [datos] ya validados, sin espacios en los extremos y con el [telefono] normalizado. */
    private fun construir(datos: DatosCliente, telefono: String): Cliente = Cliente(
        nombre = datos.nombre.trim(),
        telefono = telefono,
        correo = datos.correo.trim().takeIf { texto: String -> texto.isNotEmpty() },
        direccion = datos.direccion.trim(),
        preferencias = datos.preferencias.trim()
    )

    private fun normalizarBusqueda(texto: String): String = texto.lowercase().replace(" ", "")

    private companion object {
        val ESTADOS_EN_CURSO: Set<EstadoPedido> =
            setOf(EstadoPedido.RECEPCIONADO, EstadoPedido.EN_PREPARACION, EstadoPedido.EN_CAMINO)
    }
}
