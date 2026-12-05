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
    fun actualizarCambiaSoloLosIngredientesIndicados() {
        val antes: Map<String, Int> = inventarioRepository.inventario.value

        inventarioRepository.actualizar(mapOf("Masa" to 38, "Queso azul" to 100))

        val despues: Map<String, Int> = inventarioRepository.inventario.value
        assertEquals(antes + mapOf("Masa" to 38, "Queso azul" to 100), despues)
        assertEquals(2500, despues["Pepperoni"])
    }

    @Test
    fun inventarioReflejaCadaActualizacion() {
        val alCargar: Int? = inventarioRepository.inventario.value["Masa"]
        inventarioRepository.actualizar(mapOf("Masa" to 35))
        val trasPrimeraActualizacion: Int? = inventarioRepository.inventario.value["Masa"]
        inventarioRepository.actualizar(mapOf("Masa" to 38))
        val trasSegundaActualizacion: Int? = inventarioRepository.inventario.value["Masa"]

        assertEquals(40, alCargar)
        assertEquals(35, trasPrimeraActualizacion)
        assertEquals(38, trasSegundaActualizacion)
    }
}
