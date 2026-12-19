package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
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

    @Test
    fun reemplazarMantieneLaPosicionYLosDemasPedidos() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 3)
        val primero: Pedido = crearPedido(idPedido = 1)
        val segundo: Pedido = crearPedido(idPedido = 2)
        val tercero: Pedido = crearPedido(idPedido = 3)
        repositorio.agregar(primero)
        repositorio.agregar(segundo)
        repositorio.agregar(tercero)
        val segundoEnPreparacion: Pedido = segundo.copiar(estado = EstadoPedido.EN_PREPARACION)

        repositorio.reemplazar(segundoEnPreparacion)

        assertEquals(listOf(primero, segundoEnPreparacion, tercero), repositorio.pedidos.value)
    }

    @Test
    fun reemplazarEmiteUnaListaNueva() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 2)
        val pedido: Pedido = crearPedido(idPedido = 1)
        repositorio.agregar(pedido)
        val listaAnterior: List<Pedido> = repositorio.pedidos.value

        repositorio.reemplazar(pedido.copiar(estado = EstadoPedido.EN_PREPARACION))

        val listaNueva: List<Pedido> = repositorio.pedidos.value
        assertNotSame(listaAnterior, listaNueva)
        assertNotEquals(listaAnterior, listaNueva)
        assertEquals(EstadoPedido.RECEPCIONADO, listaAnterior.single().estado)
        assertEquals(EstadoPedido.EN_PREPARACION, listaNueva.single().estado)
    }

    @Test
    fun reemplazarConIdInexistenteLanzaIllegalArgumentException() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 2)
        val pedido: Pedido = crearPedido(idPedido = 1)
        repositorio.agregar(pedido)

        assertFailsWith<IllegalArgumentException> {
            repositorio.reemplazar(crearPedido(idPedido = 2))
        }
        assertEquals(listOf(pedido), repositorio.pedidos.value)
    }

    @Test
    fun eliminarQuitaElPedidoYNoReduceTotalRegistrados() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 3)
        val primero: Pedido = crearPedido(idPedido = 1)
        val segundo: Pedido = crearPedido(idPedido = 2)
        val tercero: Pedido = crearPedido(idPedido = 3)
        listOf(primero, segundo, tercero).forEach { pedido: Pedido -> repositorio.agregar(pedido) }
        val listaAnterior: List<Pedido> = repositorio.pedidos.value

        repositorio.eliminar(idPedido = 2)

        assertEquals(listOf(primero, tercero), repositorio.pedidos.value)
        assertNotSame(listaAnterior, repositorio.pedidos.value)
        assertEquals(3, repositorio.totalRegistrados)
    }

    @Test
    fun eliminarIdInexistenteLanzaExcepcion() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 2)
        val pedido: Pedido = crearPedido(idPedido = 1)
        repositorio.agregar(pedido)

        assertFailsWith<IllegalArgumentException> {
            repositorio.eliminar(idPedido = 2)
        }
        repositorio.eliminar(idPedido = 1)
        assertFailsWith<IllegalArgumentException> {
            repositorio.eliminar(idPedido = 1)
        }
        assertTrue(repositorio.pedidos.value.isEmpty())
        assertEquals(1, repositorio.totalRegistrados)
    }

    @Test
    fun despuesDeEliminarNoSeReutilizaElHuecoDelArreglo() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 2)
        repositorio.agregar(crearPedido(idPedido = 1))
        repositorio.agregar(crearPedido(idPedido = 2))
        repositorio.eliminar(idPedido = 1)

        assertFailsWith<IllegalArgumentException> {
            repositorio.agregar(crearPedido(idPedido = 3))
        }
        assertEquals(listOf(2), repositorio.pedidos.value.map { pedido: Pedido -> pedido.idPedido })
    }

    @Test
    fun reemplazarDespuesDeEliminarOtroPedidoSigueFuncionando() {
        val repositorio: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 3)
        val primero: Pedido = crearPedido(idPedido = 1)
        val segundo: Pedido = crearPedido(idPedido = 2)
        repositorio.agregar(primero)
        repositorio.agregar(segundo)
        repositorio.eliminar(idPedido = 1)
        val segundoEnPreparacion: Pedido = segundo.copiar(estado = EstadoPedido.EN_PREPARACION)

        repositorio.reemplazar(segundoEnPreparacion)

        assertEquals(listOf(segundoEnPreparacion), repositorio.pedidos.value)
    }
}
