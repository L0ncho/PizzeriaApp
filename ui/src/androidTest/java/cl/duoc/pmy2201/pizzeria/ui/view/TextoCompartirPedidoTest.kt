package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de [textoCompartirPedido]. Corren en el emulador porque leen los textos de strings.xml con el contexto.
 */
class TextoCompartirPedidoTest {

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val ana: Cliente = Cliente(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123"
    )

    private val matias: Repartidor = Repartidor(
        id = 1,
        nombre = "Matías Rojas",
        telefono = "+56911111111",
        disponible = false,
        distanciaKm = 3.5
    )

    private fun crearPedido(estado: EstadoPedido, repartidor: Repartidor? = null): Pedido = Pedido(
        idPedido = 7,
        cliente = ana,
        items = listOf(ItemPedido(producto = pepperoni, cantidad = 2)),
        notas = null,
        repartidor = repartidor,
        estado = estado,
        direccionEntrega = "Calle Larga 456"
    )

    @Test
    fun incluyeCadaLineaEsperada() {
        val pedido: Pedido = crearPedido(EstadoPedido.EN_CAMINO, repartidor = matias)

        val lineas: List<String> = textoCompartirPedido(pedido, contexto).lines()

        val esperadas: List<String> = listOf(
            contexto.getString(R.string.compartir_titulo, 7),
            contexto.getString(R.string.compartir_cliente, ana.nombre),
            contexto.getString(
                R.string.compartir_pizzas,
                textoPizzas(pedido.items) { tamano: TamanoPizza -> nombreTamano(tamano, contexto) }
            ),
            contexto.getString(R.string.pedido_entrega, "Calle Larga 456"),
            contexto.getString(R.string.compartir_estado, contexto.getString(R.string.estado_en_camino)),
            contexto.getString(R.string.pedido_repartidor, matias.id, matias.nombre),
            contexto.getString(R.string.compartir_total, FormatoMoneda.formatear(pedido.calcularTotal().total))
        )
        assertEquals(esperadas, lineas)
    }

    @Test
    fun incluyeElRepartidorSoloCuandoLoTiene() {
        val lineaRepartidor: String = contexto.getString(R.string.pedido_repartidor, matias.id, matias.nombre)

        val conRepartidor: String = textoCompartirPedido(crearPedido(EstadoPedido.EN_CAMINO, matias), contexto)
        val sinRepartidor: String = textoCompartirPedido(crearPedido(EstadoPedido.RECEPCIONADO), contexto)

        assertTrue(conRepartidor.lines().contains(lineaRepartidor))
        assertFalse(sinRepartidor.contains(matias.nombre))
        assertEquals(conRepartidor.lines().size - 1, sinRepartidor.lines().size)
    }

    @Test
    fun noIncluyeElTelefonoDelCliente() {
        val texto: String = textoCompartirPedido(crearPedido(EstadoPedido.RECEPCIONADO), contexto)

        assertFalse(texto.contains(ana.telefono))
        assertFalse(texto.contains("931717552"))
    }
}
