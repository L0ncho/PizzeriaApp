package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Repartidor

/** Asigna y libera repartidores a través de [repartidorRepository]. */
class AsignacionRepartidorService(private val repartidorRepository: RepartidorRepository) {

    /**
     * Toma el repartidor disponible más cercano (menor `distanciaKm`), lo deja no disponible y retorna su copia
     * actualizada, o null si no hay ninguno disponible.
     */
    fun asignar(): Repartidor? {
        val repartidor: Repartidor = repartidorRepository.repartidores.value
            .sortedBy { candidato: Repartidor -> candidato.distanciaKm }
            .find { candidato: Repartidor -> candidato.disponible }
            ?: return null
        repartidorRepository.cambiarDisponibilidad(id = repartidor.id, disponible = false)
        return repartidorRepository.repartidores.value.find { actualizado: Repartidor -> actualizado.id == repartidor.id }
    }

    /** Deja disponible al repartidor con [idRepartidor]; se usa al entregarse su pedido. */
    fun liberar(idRepartidor: Int) {
        repartidorRepository.cambiarDisponibilidad(id = idRepartidor, disponible = true)
    }
}
