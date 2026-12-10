package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.RepartidorRepositoryFalso
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AsignacionRepartidorServiceTest {

    private fun crearRepartidores(): List<Repartidor> = listOf(
        Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = true, distanciaKm = 3.5),
        Repartidor(id = 2, nombre = "Camila Fuentes", telefono = "+56922222222", disponible = false, distanciaKm = 1.2),
        Repartidor(id = 3, nombre = "Diego Soto", telefono = "+56933333333", disponible = true, distanciaKm = 2.0)
    )

    @Test
    fun asignaAlDisponibleMasCercanoYLoMarcaComoNoDisponible() {
        val repositorio: RepartidorRepositoryFalso = RepartidorRepositoryFalso(crearRepartidores())
        val servicio: AsignacionRepartidorService = AsignacionRepartidorService(repositorio)

        val asignado: Repartidor? = servicio.asignar()

        assertNotNull(asignado)
        assertEquals(3, asignado.id)
        assertFalse(asignado.disponible)
        assertFalse(repositorio.repartidores.value[2].disponible)
    }

    @Test
    fun retornaNullSiNoQuedaNingunoDisponible() {
        val repartidores: List<Repartidor> = crearRepartidores()
        val servicio: AsignacionRepartidorService = AsignacionRepartidorService(RepartidorRepositoryFalso(repartidores))

        servicio.asignar()
        servicio.asignar()
        val terceraAsignacion: Repartidor? = servicio.asignar()

        assertNull(terceraAsignacion)
    }

    @Test
    fun liberarDejaAlRepartidorDisponibleEnElRepositorio() {
        val repositorio: RepartidorRepositoryFalso = RepartidorRepositoryFalso(crearRepartidores())
        val servicio: AsignacionRepartidorService = AsignacionRepartidorService(repositorio)

        servicio.liberar(idRepartidor = 2)

        assertEquals(
            listOf(true, true, true),
            repositorio.repartidores.value.map { repartidor: Repartidor -> repartidor.disponible }
        )
    }
}
