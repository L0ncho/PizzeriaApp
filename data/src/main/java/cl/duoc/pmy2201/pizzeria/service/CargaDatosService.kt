package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository

/**
 * Carga inicial de productos, inventario y repartidores. La piden al iniciar la app y la pantalla de Inicio,
 * para que los datos existan aunque se abra primero otra sección.
 */
class CargaDatosService(
    private val productoRepository: ProductoRepository,
    private val inventarioRepository: InventarioRepository,
    private val repartidorRepository: RepartidorRepository
) {

    /**
     * Carga los tres repositorios y retorna sus errores de carga, en ese orden.
     * Llamarla de nuevo no relee los archivos.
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
