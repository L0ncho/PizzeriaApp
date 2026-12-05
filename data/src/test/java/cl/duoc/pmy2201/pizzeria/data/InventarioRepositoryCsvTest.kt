package cl.duoc.pmy2201.pizzeria.data

import java.io.InputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InventarioRepositoryCsvTest {

    private val inventarioRepository: InventarioRepositoryCsv = InventarioRepositoryCsv()

    @Test
    fun antesDeCargarElInventarioYLosErroresEstanVacios() {
        val inventario: Map<String, Int> = inventarioRepository.inventario.value

        assertTrue(inventario.isEmpty())
        assertTrue(inventarioRepository.erroresDeCarga().isEmpty())
    }

    @Test
    fun cargaElInventarioSinErroresDeCarga() {
        inventarioRepository.cargar()

        val inventario: Map<String, Int> = inventarioRepository.inventario.value

        assertEquals(16, inventario.size)
        assertEquals(40, inventario["Masa"])
        assertTrue(inventarioRepository.erroresDeCarga().isEmpty())
    }

    @Test
    fun cargarDosVecesNoDuplicaNiRecargaElInventario() {
        var aperturas: Int = 0
        val lectorQueCuenta: LectorCsv = LectorCsv(abrirArchivo = { nombre: String ->
            aperturas++
            InventarioRepositoryCsvTest::class.java.classLoader.getResourceAsStream(nombre) as InputStream?
        })
        val repositorio: InventarioRepositoryCsv = InventarioRepositoryCsv(lectorQueCuenta)

        repositorio.cargar()
        repositorio.actualizar(mapOf("Masa" to 35))
        repositorio.cargar()

        val inventario: Map<String, Int> = repositorio.inventario.value
        assertEquals(1, aperturas)
        assertEquals(16, inventario.size)
        assertEquals(35, inventario["Masa"])
    }

    @Test
    fun actualizarCambiaSoloLosIngredientesIndicados() {
        inventarioRepository.cargar()
        val antes: Map<String, Int> = inventarioRepository.inventario.value

        inventarioRepository.actualizar(mapOf("Masa" to 38, "Queso azul" to 100))

        val despues: Map<String, Int> = inventarioRepository.inventario.value
        assertEquals(antes + mapOf("Masa" to 38, "Queso azul" to 100), despues)
        assertEquals(2500, despues["Pepperoni"])
    }

    @Test
    fun inventarioReflejaCadaActualizacion() {
        inventarioRepository.cargar()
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
