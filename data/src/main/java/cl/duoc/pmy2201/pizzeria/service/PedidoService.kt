package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido

/**
 * Registra los pedidos del día: verifica y descuenta ingredientes, asigna repartidor
 * y crea cada pedido con idPedido autoincremental, partiendo en 1.
 * No guarda datos propios: los pedidos se guardan y se leen en [pedidoRepository].
 */
class PedidoService(
    private val inventarioService: InventarioService,
    private val asignacionRepartidorService: AsignacionRepartidorService,
    private val pedidoRepository: PedidoRepository
) {

    /**
     * Registra un pedido con los [items] del [cliente], para entregar en [direccionEntrega]
     * (por defecto, la dirección del cliente):
     * - [ResultadoRegistro.SinCapacidad] si ya se alcanzó [CAPACIDAD_PEDIDOS_DIA]; no se modifica nada.
     * - [ResultadoRegistro.Rechazado] si faltan ingredientes; no se modifica el inventario.
     * - [ResultadoRegistro.Registrado] si hay ingredientes: descuenta las cantidades acumuladas de todos
     *   los items en una sola operación, crea el pedido, le asigna el repartidor disponible más cercano
     *   y lo guarda en el repositorio. Su idPedido es la cantidad de pedidos ya guardados + 1.
     *
     * La capacidad se comprueba antes de guardar, porque el repositorio lanza una excepción si ya no caben pedidos.
     */
    fun registrarPedido(
        cliente: Cliente,
        items: List<ItemPedido>,
        notas: String?,
        direccionEntrega: String = cliente.direccion
    ): ResultadoRegistro {
        val cantidadPedidos: Int = pedidoRepository.pedidos.value.size
        if (cantidadPedidos >= CAPACIDAD_PEDIDOS_DIA) return ResultadoRegistro.SinCapacidad

        return when (val verificacion: ResultadoVerificacion = inventarioService.verificar(items)) {
            is ResultadoVerificacion.Insuficiente -> ResultadoRegistro.Rechazado(resultado = verificacion)
            ResultadoVerificacion.Disponible -> {
                inventarioService.prepararLote(items)
                val pedido: Pedido = Pedido(
                    idPedido = cantidadPedidos + 1,
                    cliente = cliente,
                    items = items,
                    notas = notas,
                    repartidor = asignacionRepartidorService.asignar(),
                    direccionEntrega = direccionEntrega
                )
                pedidoRepository.agregar(pedido)
                ResultadoRegistro.Registrado(pedido = pedido)
            }
        }
    }

    /** Devuelve los pedidos registrados en el día como arreglo, en orden de registro. */
    fun pedidosDelDia(): Array<Pedido> = pedidoRepository.pedidos.value.toTypedArray()

    /** Devuelve el pedido con el [id] indicado, o null si no existe. */
    fun buscarPorId(id: Int): Pedido? = pedidosDelDia().find { pedido: Pedido -> pedido.idPedido == id }

    companion object {
        const val CAPACIDAD_PEDIDOS_DIA: Int = 100
    }
}
