package cl.duoc.pmy2201.pizzeria.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InventarioRepositoryCsvTest {

    private val inventarioRepository: InventarioRepositoryCsv = InventarioRepositoryCsv()

    @Test
    fun cargaElInventarioSinErroresDeCarga() {
        val inventario: Map<String, Int> = inventarioRepository.inventario.value

        assertEquals(16, inventario.size)
        assertEquals(40, inventario["Masa"])
        assertTrue(inventarioRepository.erroresDeCarga().isEmpty())
    }

    @Test
    fun descontarRestaDeTodosLosIngredientesIndicados() {
        inventarioRepository.descontar(mapOf("Masa" to 2, "Queso azul" to 50))

        val inventario: Map<String, Int> = inventarioRepository.inventario.value
        assertEquals(38, inventario["Masa"])
        assertEquals(100, inventario["Queso azul"])
        assertEquals(2500, inventario["Pepperoni"])
    }

    @Test
    fun sumarAumentaElStock() {
        inventarioRepository.sumar("Orégano", 50)

        val inventario: Map<String, Int> = inventarioRepository.inventario.value
        assertEquals(250, inventario["Orégano"])
    }

    @Test
    fun inventarioReflejaCadaCambio() {
        val alCargar: Int? = inventarioRepository.inventario.value["Masa"]
        inventarioRepository.descontar(mapOf("Masa" to 5))
        val trasDescontar: Int? = inventarioRepository.inventario.value["Masa"]
        inventarioRepository.sumar("Masa", 3)
        val trasSumar: Int? = inventarioRepository.inventario.value["Masa"]

        assertEquals(40, alCargar)
        assertEquals(35, trasDescontar)
        assertEquals(38, trasSumar)
    }
}
