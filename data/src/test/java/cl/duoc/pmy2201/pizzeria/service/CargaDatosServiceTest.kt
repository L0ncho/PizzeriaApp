package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.InventarioRepositoryCsv
import cl.duoc.pmy2201.pizzeria.data.LectorCsv
import cl.duoc.pmy2201.pizzeria.data.ProductoRepositoryCsv
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepositoryCsv
import java.io.InputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CargaDatosServiceTest {

    private val erroresSinArchivos: List<String> = listOf(
        "No se encontró el archivo 'recetas.csv'.",
        "No se encontró el archivo 'pizzas.csv'.",
        "No se encontró el archivo 'inventario.csv'.",
        "No se encontró el archivo 'repartidores.csv'."
    )

    private fun crearServicio(
        productoRepository: ProductoRepositoryCsv,
        inventarioRepository: InventarioRepositoryCsv,
        repartidorRepository: RepartidorRepositoryCsv
    ): CargaDatosService = CargaDatosService(
        productoRepository = productoRepository,
        inventarioRepository = inventarioRepository,
        repartidorRepository = repartidorRepository
    )

    @Test
    fun cargarLeeLosTresRepositoriosSinErrores() {
        val productoRepository: ProductoRepositoryCsv = ProductoRepositoryCsv()
        val inventarioRepository: InventarioRepositoryCsv = InventarioRepositoryCsv()
        val repartidorRepository: RepartidorRepositoryCsv = RepartidorRepositoryCsv()
        val servicio: CargaDatosService = crearServicio(productoRepository, inventarioRepository, repartidorRepository)

        val errores: List<String> = servicio.cargar()

        assertTrue(errores.isEmpty())
        assertTrue(productoRepository.productos.value.isNotEmpty())
        assertTrue(inventarioRepository.inventario.value.isNotEmpty())
        assertTrue(repartidorRepository.repartidores.value.isNotEmpty())
    }

    @Test
    fun cargarUneLosErroresDeLosTresRepositoriosEnOrden() {
        val lector: LectorCsv = LectorCsv(abrirArchivo = { _: String -> null })
        val servicio: CargaDatosService = crearServicio(
            productoRepository = ProductoRepositoryCsv(lector),
            inventarioRepository = InventarioRepositoryCsv(lector),
            repartidorRepository = RepartidorRepositoryCsv(lector)
        )

        val errores: List<String> = servicio.cargar()

        assertEquals(erroresSinArchivos, errores)
    }

    @Test
    fun segundaLlamadaNoReleeLosArchivosNiDuplicaLosErrores() {
        val archivosAbiertos: MutableList<String> = mutableListOf()
        val lector: LectorCsv = LectorCsv(abrirArchivo = { nombre: String ->
            archivosAbiertos.add(nombre)
            null as InputStream?
        })
        val servicio: CargaDatosService = crearServicio(
            productoRepository = ProductoRepositoryCsv(lector),
            inventarioRepository = InventarioRepositoryCsv(lector),
            repartidorRepository = RepartidorRepositoryCsv(lector)
        )

        servicio.cargar()
        val errores: List<String> = servicio.cargar()

        assertEquals(erroresSinArchivos, errores)
        assertEquals(4, archivosAbiertos.size)
    }
}
