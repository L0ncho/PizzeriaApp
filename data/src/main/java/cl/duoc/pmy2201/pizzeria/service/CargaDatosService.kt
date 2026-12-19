package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository

/**
 * Carga inicial de los datos de la app: productos, inventario y repartidores.
 */
class CargaDatosService(
    private val productoRepository: ProductoRepository,
    private val inventarioRepository: InventarioRepository,
    private val repartidorRepository: RepartidorRepository
) {

    /**
     * Carga los tres repositorios y retorna sus errores de carga unidos, en ese orden.
     * Llamarla de nuevo no relee los archivos, porque los repositorios no vuelven a cargar.
     */
    fun cargar(): List<String> {
        productoRepository.cargar()
        inventarioRepository.cargar()
        repartidorRepository.cargar()
        return productoRepository.erroresDeCarga() +
            inventarioRepository.erroresDeCarga() +
            repartidorRepository.erroresDeCarga()
    }
}
