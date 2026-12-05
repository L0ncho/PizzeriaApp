package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.PizzaDeLaCasa
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.esPromocionable
import java.io.InputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProductoRepositoryCsvTest {

    private val productoRepository: ProductoRepositoryCsv = ProductoRepositoryCsv()

    private fun buscarJamonChampinon(): Producto? =
        productoRepository.productos.value.find { producto: Producto -> producto.nombre == "Jamón Champiñón" }

    @Test
    fun antesDeCargarNoHayProductosNiErrores() {
        val productos: List<Producto> = productoRepository.productos.value

        assertTrue(productos.isEmpty())
        assertTrue(productoRepository.erroresDeCarga().isEmpty())
    }

    @Test
    fun catalogoTieneSeisProductosSinErroresDeCarga() {
        productoRepository.cargar()

        val productos: List<Producto> = productoRepository.productos.value

        assertEquals(6, productos.size)
        assertTrue(productoRepository.erroresDeCarga().isEmpty())
    }

    @Test
    fun cargarDosVecesNoDuplicaNiVuelveALeerLosArchivos() {
        var aperturas: Int = 0
        val lectorQueCuenta: LectorCsv = LectorCsv(abrirArchivo = { nombre: String ->
            aperturas++
            ProductoRepositoryCsvTest::class.java.classLoader.getResourceAsStream(nombre) as InputStream?
        })
        val repositorio: ProductoRepositoryCsv = ProductoRepositoryCsv(lectorQueCuenta)

        repositorio.cargar()
        repositorio.cargar()

        assertEquals(6, repositorio.productos.value.size)
        assertEquals(2, aperturas)
    }

    @Test
    fun jamonChampinonEsPizzaDeLaCasaPromocionable() {
        productoRepository.cargar()

        val producto: Producto? = buscarJamonChampinon()

        val pizza: PizzaDeLaCasa = assertIs<PizzaDeLaCasa>(assertNotNull(producto))
        assertEquals(11490.0, pizza.precio)
        assertTrue(esPromocionable(pizza))
    }

    @Test
    fun recetaDeJamonChampinonTieneCincoIngredientes() {
        productoRepository.cargar()

        val producto: Producto = assertNotNull(buscarJamonChampinon())

        assertEquals(
            mapOf(
                "Masa" to 1,
                "Salsa de tomate" to 150,
                "Queso mozzarella" to 250,
                "Jamón" to 100,
                "Champiñón" to 100
            ),
            producto.ingredientes
        )
    }
}
