package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Repartidor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RepartidorRepositoryCsvTest {

    private val repartidorRepository: RepartidorRepositoryCsv = RepartidorRepositoryCsv()

    @Test
    fun antesDeCargarNoHayRepartidoresNiErrores() {
        val repartidores: List<Repartidor> = repartidorRepository.obtenerTodos()

        assertTrue(repartidores.isEmpty())
        assertTrue(repartidorRepository.erroresDeCarga().isEmpty())
    }

    @Test
    fun cargaLosRepartidoresDelArchivoSinErrores() {
        repartidorRepository.cargar()

        val repartidores: List<Repartidor> = repartidorRepository.obtenerTodos()

        assertTrue(repartidorRepository.erroresDeCarga().isEmpty())
        assertEquals(listOf(1, 2, 3), repartidores.map { repartidor: Repartidor -> repartidor.id })
        assertEquals(
            listOf("Matías Rojas", "Camila Fuentes", "Diego Soto"),
            repartidores.map { repartidor: Repartidor -> repartidor.nombre }
        )
        assertEquals(listOf(true, false, true), repartidores.map { repartidor: Repartidor -> repartidor.disponible })
        assertEquals(listOf(3.5, 1.2, 2.0), repartidores.map { repartidor: Repartidor -> repartidor.distanciaKm })
    }

    @Test
    fun cambiarDisponibilidadCambiaSoloElRepartidorIndicado() {
        repartidorRepository.cargar()

        repartidorRepository.cambiarDisponibilidad(id = 1, disponible = false)

        val repartidores: List<Repartidor> = repartidorRepository.obtenerTodos()
        assertEquals(listOf(false, false, true), repartidores.map { repartidor: Repartidor -> repartidor.disponible })
    }

    @Test
    fun cambiarDisponibilidadConIdInexistenteNoCambiaNada() {
        repartidorRepository.cargar()

        repartidorRepository.cambiarDisponibilidad(id = 99, disponible = false)

        val repartidores: List<Repartidor> = repartidorRepository.obtenerTodos()
        assertEquals(listOf(1, 2, 3), repartidores.map { repartidor: Repartidor -> repartidor.id })
        assertEquals(listOf(true, false, true), repartidores.map { repartidor: Repartidor -> repartidor.disponible })
    }
}
