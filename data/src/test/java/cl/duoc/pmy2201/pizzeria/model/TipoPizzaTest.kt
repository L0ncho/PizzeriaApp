package cl.duoc.pmy2201.pizzeria.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TipoPizzaTest {

    private val receta: Map<String, Int> = mapOf("Masa" to 1, "Queso mozzarella" to 150)

    private val pepperoni: PizzaClasica = PizzaClasica(nombre = "Pepperoni", precio = 11990.0, ingredientes = receta)

    private val cuatroQuesos: PizzaEspecial =
        PizzaEspecial(nombre = "Cuatro Quesos", precio = 13990.0, ingredientes = receta)

    private val jamonChampinon: PizzaDeLaCasa =
        PizzaDeLaCasa(nombre = "Jamón Champiñón", precio = 11490.0, ingredientes = receta)

    private val napolitana: PizzaClasica = PizzaClasica(nombre = "Napolitana", precio = 10990.0, ingredientes = receta)

    private val carta: List<Producto> = listOf(pepperoni, cuatroQuesos, jamonChampinon, napolitana)

    @Test
    fun pizzaClasicaEsDeTipoClasica() {
        assertEquals(TipoPizza.CLASICA, tipoDePizza(pepperoni))
    }

    @Test
    fun pizzaEspecialEsDeTipoEspecial() {
        assertEquals(TipoPizza.ESPECIAL, tipoDePizza(cuatroQuesos))
    }

    @Test
    fun pizzaDeLaCasaEsDeTipoDeLaCasa() {
        assertEquals(TipoPizza.DE_LA_CASA, tipoDePizza(jamonChampinon))
    }

    @Test
    fun productoQueNoEsPizzaNoTieneTipo() {
        val bebida: Producto = Producto(
            nombre = "Agua",
            precio = 1500.0,
            ingredientes = emptyMap(),
            categoria = Categoria.BEBIDA
        )

        assertNull(tipoDePizza(bebida))
    }

    @Test
    fun filtrarSinTipoRetornaTodosLosProductos() {
        assertEquals(carta, filtrarPorTipo(carta, tipo = null))
    }

    @Test
    fun filtrarPorTipoRetornaSoloLosDeEseTipoEnSuOrden() {
        assertEquals(listOf<Producto>(pepperoni, napolitana), filtrarPorTipo(carta, TipoPizza.CLASICA))
        assertEquals(listOf<Producto>(cuatroQuesos), filtrarPorTipo(carta, TipoPizza.ESPECIAL))
        assertEquals(listOf<Producto>(jamonChampinon), filtrarPorTipo(carta, TipoPizza.DE_LA_CASA))
    }
}
