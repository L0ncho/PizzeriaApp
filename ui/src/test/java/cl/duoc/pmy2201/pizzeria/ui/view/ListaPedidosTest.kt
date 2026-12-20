package cl.duoc.pmy2201.pizzeria.ui.view

import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import kotlin.test.Test
import kotlin.test.assertEquals

class ListaPedidosTest {

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val napolitana: PizzaClasica = PizzaClasica(
        nombre = "Napolitana",
        precio = 10990.0,
        ingredientes = mapOf("Masa" to 1, "Tomate" to 150)
    )

    @Test
    fun textoPizzasConUnItemMuestraCantidadYNombre() {
        val texto: String = textoPizzas(listOf(ItemPedido(producto = pepperoni, cantidad = 2))) { _: TamanoPizza -> null }

        assertEquals("2 x Pepperoni", texto)
    }

    @Test
    fun textoPizzasConDosItemsLosSeparaConComaEnSuOrden() {
        val texto: String = textoPizzas(
            listOf(
                ItemPedido(producto = pepperoni, cantidad = 2),
                ItemPedido(producto = napolitana, cantidad = 1)
            )
        ) { _: TamanoPizza -> null }

        assertEquals("2 x Pepperoni, 1 x Napolitana", texto)
    }

    @Test
    fun textoPizzasAgregaElTamanoSoloCuandoTieneNombre() {
        val texto: String = textoPizzas(
            listOf(
                ItemPedido(producto = pepperoni, cantidad = 2, tamano = TamanoPizza.FAMILIAR),
                ItemPedido(producto = napolitana, cantidad = 1, tamano = TamanoPizza.MEDIANA)
            )
        ) { tamano: TamanoPizza -> if (tamano == TamanoPizza.FAMILIAR) "Familiar" else null }

        assertEquals("2 x Pepperoni (Familiar), 1 x Napolitana", texto)
    }

    @Test
    fun textoDetallePizzaMuestraTamanoEIngredientesEnElOrdenDeLaReceta() {
        val texto: String = textoDetallePizza(
            ItemPedido(producto = pepperoni, cantidad = 2, tamano = TamanoPizza.FAMILIAR)
        ) { tamano: TamanoPizza -> if (tamano == TamanoPizza.FAMILIAR) "Familiar" else null }

        assertEquals("2 x Pepperoni (Familiar): Masa, Pepperoni", texto)
    }

    @Test
    fun textoDetallePizzaSinNombreDeTamanoOmiteElTamano() {
        val texto: String = textoDetallePizza(
            ItemPedido(producto = napolitana, cantidad = 1, tamano = TamanoPizza.MEDIANA)
        ) { _: TamanoPizza -> null }

        assertEquals("1 x Napolitana: Masa, Tomate", texto)
    }
}
