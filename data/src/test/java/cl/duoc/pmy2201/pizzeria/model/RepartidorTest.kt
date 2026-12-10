package cl.duoc.pmy2201.pizzeria.model

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RepartidorTest {

    private val matias: Repartidor = Repartidor(
        id = 1,
        nombre = "Matías Rojas",
        telefono = "+56911111111",
        disponible = false,
        distanciaKm = 3.5
    )

    private val camila: Repartidor = Repartidor(
        id = 2,
        nombre = "Camila Fuentes",
        telefono = "+56922222222",
        disponible = false,
        distanciaKm = 1.2
    )

    private val ana: Cliente = Cliente(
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

    private fun crearPedido(estado: EstadoPedido, repartidor: Repartidor?): Pedido = Pedido(
        idPedido = 1,
        cliente = ana,
        items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
        notas = null,
        repartidor = repartidor,
        fecha = LocalDate.of(2026, 11, 4),
        estado = estado
    )

    @Test
    fun entregarPedidoEnCaminoRetornaPedidoEntregadoSinModificarElOriginal() {
        val pedido: Pedido = crearPedido(estado = EstadoPedido.EN_CAMINO, repartidor = matias)

        val entregado: Pedido? = matias.entregarPedido(pedido)

        assertNotNull(entregado)
        assertEquals(EstadoPedido.ENTREGADO, entregado.estado)
        assertEquals(pedido.idPedido, entregado.idPedido)
        assertSame(matias, entregado.repartidor)
        assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)
        assertFalse(matias.disponible)
    }

    @Test
    fun entregarPedidoQueNoEstaEnCaminoRetornaNull() {
        val estadosNoEnCamino: List<EstadoPedido> = EstadoPedido.entries.filter { estado: EstadoPedido ->
            estado != EstadoPedido.EN_CAMINO
        }

        estadosNoEnCamino.forEach { estado: EstadoPedido ->
            val pedido: Pedido = crearPedido(estado = estado, repartidor = matias)

            assertNull(matias.entregarPedido(pedido), "Estado $estado")
            assertEquals(estado, pedido.estado)
        }
    }

    @Test
    fun entregarPedidoDeOtroRepartidorRetornaNull() {
        val pedidoDeCamila: Pedido = crearPedido(estado = EstadoPedido.EN_CAMINO, repartidor = camila)
        val pedidoSinRepartidor: Pedido = crearPedido(estado = EstadoPedido.EN_CAMINO, repartidor = null)

        assertNull(matias.entregarPedido(pedidoDeCamila))
        assertNull(matias.entregarPedido(pedidoSinRepartidor))
        assertEquals(EstadoPedido.EN_CAMINO, pedidoDeCamila.estado)
    }

    @Test
    fun copiarNoModificaElOriginal() {
        val copia: Repartidor = matias.copiar(disponible = true)

        assertTrue(copia.disponible)
        assertFalse(matias.disponible)
        assertEquals(matias.id, copia.id)
        assertEquals(matias.nombre, copia.nombre)
        assertEquals(matias.telefono, copia.telefono)
        assertEquals(matias.distanciaKm, copia.distanciaKm)
    }
}
