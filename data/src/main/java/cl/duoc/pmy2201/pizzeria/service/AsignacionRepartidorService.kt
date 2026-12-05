package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Repartidor

/**
 * Asigna repartidores disponibles a los pedidos.
 */
class AsignacionRepartidorService(private val repartidorRepository: RepartidorRepository) {

    /**
     * Toma el repartidor disponible más cercano (menor distanciaKm), lo marca como no disponible y lo retorna.
     * Retorna null si no hay ninguno disponible.
     */
    fun asignar(): Repartidor? {
        val repartidor: Repartidor? = repartidorRepository.obtenerTodos()
            .sortedBy { candidato: Repartidor -> candidato.distanciaKm }
            .find { candidato: Repartidor -> candidato.disponible }
        if (repartidor != null) {
            repartidorRepository.cambiarDisponibilidad(id = repartidor.id, disponible = false)
        }
        return repartidor
    }
}
