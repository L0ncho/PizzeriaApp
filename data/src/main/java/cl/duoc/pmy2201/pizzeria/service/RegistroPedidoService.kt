package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.util.esCantidadValida
import cl.duoc.pmy2201.pizzeria.util.esCorreoValido
import cl.duoc.pmy2201.pizzeria.util.esDireccionValida
import cl.duoc.pmy2201.pizzeria.util.esNombreValido
import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono

/**
 * Registra pedidos desde el formulario de Nuevo pedido y entrega el resumen del día. Usa [ClienteService]
 * para identificar o agregar al cliente y [PedidoService] para registrar el pedido.
 */
class RegistroPedidoService(
    private val clienteService: ClienteService,
    private val pedidoService: PedidoService
) {

    /**
     * Registra el pedido de [solicitud]. Las pizzas con cantidad mayor que 0 forman las líneas, todas con el
     * tamaño de la solicitud.
     * - [ResultadoSolicitud.DatosInvalidos] con todos los campos inválidos: los de [validarCliente],
     *   [CampoPedido.PRODUCTO] si no hay ninguna pizza, o si no, [CampoPedido.CANTIDAD] si alguna cantidad o el
     *   total no cumple [esCantidadValida]. No registra nada.
     * - Si el cliente no existe (ver [ClienteService.buscar]), lo registra antes del pedido, así que queda
     *   agregado aunque el pedido no se registre. Si ya existía, conserva su dirección.
     * - La dirección del formulario es la dirección de entrega del pedido.
     * - Retorna [ResultadoSolicitud.Registrado], [ResultadoSolicitud.SinStock] o [ResultadoSolicitud.SinCapacidad]
     *   según el resultado de [PedidoService.registrarPedido].
     */
    fun registrar(solicitud: SolicitudPedido): ResultadoSolicitud {
        val telefono: String? = normalizarTelefono(solicitud.telefono)
        val correo: String? = solicitud.correo.trim().takeIf { texto: String -> texto.isNotEmpty() }
        val items: List<ItemPedido> = solicitud.cantidades
            .filter { entrada: Map.Entry<Producto, Int> -> entrada.value > 0 }
            .map { entrada: Map.Entry<Producto, Int> ->
                ItemPedido(producto = entrada.key, cantidad = entrada.value, tamano = solicitud.tamano)
            }
        val cantidadesValidas: Boolean =
            items.all { item: ItemPedido -> esCantidadValida(item.cantidad) } &&
                esCantidadValida(items.sumOf { item: ItemPedido -> item.cantidad })

        val camposInvalidos: Set<CampoPedido> = validarCliente(
            nombre = solicitud.nombre,
            telefono = solicitud.telefono,
            correo = solicitud.correo,
            direccion = solicitud.direccion
        ) + buildSet {
            if (items.isEmpty()) add(CampoPedido.PRODUCTO) else if (!cantidadesValidas) add(CampoPedido.CANTIDAD)
        }
        if (camposInvalidos.isNotEmpty() || telefono == null) {
            return ResultadoSolicitud.DatosInvalidos(campos = camposInvalidos)
        }

        val nombre: String = solicitud.nombre.trim()
        val direccion: String = solicitud.direccion.trim()
        val existente: Cliente? = clienteService.buscar(nombre = nombre, correo = correo, telefono = telefono)
        val clienteAgregado: Boolean = existente == null
        val cliente: Cliente = existente ?: registrarCliente(
            nombre = nombre,
            telefono = telefono,
            correo = correo,
            direccion = direccion
        )
        val clienteRecurrente: Boolean = pedidoService.pedidosDelDia().any { pedido: Pedido -> pedido.cliente == cliente }
        val notas: String? = solicitud.notas.trim().takeIf { texto: String -> texto.isNotEmpty() }

        val resultado: ResultadoRegistro = pedidoService.registrarPedido(
            cliente = cliente,
            items = items,
            notas = notas,
            direccionEntrega = direccion
        )
        return when (resultado) {
            is ResultadoRegistro.Registrado ->
                ResultadoSolicitud.Registrado(pedido = resultado.pedido, clienteRecurrente = clienteRecurrente)
            is ResultadoRegistro.Rechazado -> ResultadoSolicitud.SinStock(
                ingredientesFaltantes = resultado.resultado.ingredientesFaltantes,
                clienteAgregado = clienteAgregado
            )
            ResultadoRegistro.SinCapacidad -> ResultadoSolicitud.SinCapacidad(clienteAgregado = clienteAgregado)
        }
    }

    /**
     * Retorna los campos del cliente que no son válidos, para revisarlos antes de elegir las pizzas:
     * nombre ([esNombreValido]), teléfono ([normalizarTelefono]), correo ([esCorreoValido]; vacío es válido
     * y significa "sin correo") y dirección ([esDireccionValida]).
     */
    fun validarCliente(nombre: String, telefono: String, correo: String, direccion: String): Set<CampoPedido> {
        val correoRecortado: String = correo.trim()
        return buildSet {
            if (!esNombreValido(nombre)) add(CampoPedido.NOMBRE)
            if (normalizarTelefono(telefono) == null) add(CampoPedido.TELEFONO)
            if (correoRecortado.isNotEmpty() && !esCorreoValido(correoRecortado)) add(CampoPedido.CORREO)
            if (!esDireccionValida(direccion)) add(CampoPedido.DIRECCION)
        }
    }

    /** Retorna el resumen del día (ver [ResumenDia]). */
    fun resumen(): ResumenDia = ResumenDia(
        totalClientes = clienteService.clientesDelDia().size,
        totalPedidos = pedidoService.pedidosDelDia().size,
        nombreUltimoCliente = clienteService.ultimoRegistrado()?.nombre
    )

    /** Crea un cliente nuevo, lo registra en [clienteService] y retorna esa misma instancia. */
    private fun registrarCliente(nombre: String, telefono: String, correo: String?, direccion: String): Cliente {
        val nuevo: Cliente = Cliente(nombre = nombre, telefono = telefono, correo = correo, direccion = direccion)
        clienteService.registrar(nuevo)
        return nuevo
    }
}
