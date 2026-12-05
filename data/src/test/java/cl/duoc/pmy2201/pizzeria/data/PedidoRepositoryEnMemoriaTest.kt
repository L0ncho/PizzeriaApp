package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PedidoRepositoryEnMemoriaTest {

    private val cliente: Cliente = Cliente(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123"
    )

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private fun crearPedido(idPedido: Int): Pedido = Pedido(
        idPedido = idPedido,
        cliente = cliente,
        items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
        notas = null
    )

    @Test
    fun empiezaSinPedidos() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 2)

        val pedidos: List<Pedido> = repositorio.pedidos.value

        assertTrue(pedidos.isEmpty())
    }

    @Test
    fun agregarUnPedidoLoMuestraEnPedidos() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 2)
        val pedido: Pedido = crearPedido(idPedido = 1)

        repositorio.agregar(pedido)

        assertEquals(listOf(pedido), repositorio.pedidos.value)
    }

    @Test
    fun mantieneElOrdenDeRegistro() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 3)
        val primero: Pedido = crearPedido(idPedido = 1)
        val segundo: Pedido = crearPedido(idPedido = 2)
        val tercero: Pedido = crearPedido(idPedido = 3)

        repositorio.agregar(primero)
        repositorio.agregar(segundo)
        repositorio.agregar(tercero)

        assertEquals(listOf(primero, segundo, tercero), repositorio.pedidos.value)
    }

    @Test
    fun agregarConElArregloLlenoLanzaIllegalArgumentException() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 2)
        repositorio.agregar(crearPedido(idPedido = 1))
        repositorio.agregar(crearPedido(idPedido = 2))

        assertFailsWith<IllegalArgumentException> {
            repositorio.agregar(crearPedido(idPedido = 3))
        }
        assertEquals(2, repositorio.pedidos.value.size)
    }
}
