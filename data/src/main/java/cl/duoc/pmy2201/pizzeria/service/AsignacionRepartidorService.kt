package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Repartidor

/**
 * Asigna repartidores disponibles a los pedidos.
 */
class AsignacionRepartidorService(private val repartidorRepository: RepartidorRepository) {

    /**
     * Toma el repartidor disponible más cercano (menor distanciaKm), lo marca como no disponible en el repositorio
     * y retorna su copia actualizada (ya no disponible). Retorna null si no hay ninguno disponible.
     */
    fun asignar(): Repartidor? {
        val repartidor: Repartidor = repartidorRepository.repartidores.value
            .sortedBy { candidato: Repartidor -> candidato.distanciaKm }
            .find { candidato: Repartidor -> candidato.disponible }
            ?: return null
        repartidorRepository.cambiarDisponibilidad(id = repartidor.id, disponible = false)
        return repartidorRepository.repartidores.value.find { actualizado: Repartidor -> actualizado.id == repartidor.id }
    }

    /** Deja disponible en el repositorio al repartidor con id [idRepartidor], por ejemplo al entregar un pedido. */
    fun liberar(idRepartidor: Int) {
        repartidorRepository.cambiarDisponibilidad(id = idRepartidor, disponible = true)
    }
}
