package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.model.Categoria
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class InventarioServiceTest {

    private val cuatroQuesos: Producto = Producto(
        nombre = "Cuatro Quesos",
        precio = 13990.0,
        ingredientes = mapOf("Queso mozzarella" to 150, "Queso azul" to 60),
        categoria = Categoria.PIZZA
    )

    private fun crearInventario(): MutableMap<String, Int> =
        mutableMapOf("Queso mozzarella" to 8000, "Queso azul" to 150)

    @Test
    fun stockSuficienteRetornaDisponible() {
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(crearInventario()))

        val resultado: ResultadoVerificacion = inventarioService.verificar(listOf(ItemPedido(producto = cuatroQuesos, cantidad = 2)))

        assertIs<ResultadoVerificacion.Disponible>(resultado)
    }

    @Test
    fun quesoAzulInsuficienteRetornaFaltanteSinModificarInventario() {
        val inventario: MutableMap<String, Int> = crearInventario()
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(inventario))

        val resultado: ResultadoVerificacion = inventarioService.verificar(listOf(ItemPedido(producto = cuatroQuesos, cantidad = 3)))

        val insuficiente: ResultadoVerificacion.Insuficiente = assertIs<ResultadoVerificacion.Insuficiente>(resultado)
        assertEquals(mapOf("Queso azul" to 30), insuficiente.faltantes)
        assertEquals(crearInventario(), inventario)
    }

    @Test
    fun descontarConStockInsuficienteLanzaExcepcionSinModificarIngredientes() {
        val inventario: MutableMap<String, Int> = crearInventario()
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(inventario))

        assertFailsWith<IllegalArgumentException> {
            inventarioService.descontar(mapOf("Queso mozzarella" to 300, "Queso azul" to 200))
        }

        assertEquals(crearInventario(), inventario)
    }

    @Test
    fun prepararLoteConPizzasQueCompartenIngredientesDescuentaLaSumaAcumulada() {
        val hawaiana: Producto = Producto(
            nombre = "Hawaiana",
            precio = 11990.0,
            ingredientes = mapOf(
                "Masa" to 1,
                "Salsa de tomate" to 150,
                "Queso mozzarella" to 250,
                "Jamón" to 120,
                "Piña" to 120
            ),
            categoria = Categoria.PIZZA
        )
        val inventario: MutableMap<String, Int> = mutableMapOf(
            "Masa" to 40,
            "Salsa de tomate" to 6000,
            "Queso mozzarella" to 8000,
            "Queso azul" to 150,
            "Jamón" to 2000,
            "Piña" to 1500
        )
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(inventario))

        val descontados: Map<String, Int> = inventarioService.prepararLote(
            listOf(
                ItemPedido(producto = cuatroQuesos, cantidad = 2),
                ItemPedido(producto = hawaiana, cantidad = 1)
            )
        )

        assertEquals(
            mapOf(
                "Queso mozzarella" to 550,
                "Queso azul" to 120,
                "Masa" to 1,
                "Salsa de tomate" to 150,
                "Jamón" to 120,
                "Piña" to 120
            ),
            descontados
        )
        assertEquals(
            mapOf(
                "Masa" to 39,
                "Salsa de tomate" to 5850,
                "Queso mozzarella" to 7450,
                "Queso azul" to 30,
                "Jamón" to 1880,
                "Piña" to 1380
            ),
            inventario
        )
    }

    @Test
    fun reabastecerConCantidadQueDesbordaLanzaExcepcionSinCambiarStock() {
        val inventario: MutableMap<String, Int> = crearInventario()
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(inventario))

        assertFailsWith<ArithmeticException> {
            inventarioService.reabastecer("Queso azul", Int.MAX_VALUE)
        }

        assertEquals(crearInventario(), inventario)
    }

    @Test
    fun puedePrepararCuatroQuesosHastaQueSeAgotaElQuesoAzul() {
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(crearInventario()))

        val antesDelLote: Boolean = inventarioService.puedePreparar(cuatroQuesos)
        inventarioService.prepararLote(listOf(ItemPedido(producto = cuatroQuesos, cantidad = 2)))
        val despuesDelLote: Boolean = inventarioService.puedePreparar(cuatroQuesos)

        assertTrue(antesDelLote)
        assertFalse(despuesDelLote)
    }

    @Test
    fun disponibilidadMarcaTrueElProductoQueAlcanzaYFalseElQueNo() {
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(crearInventario()))
        val conIngredienteFaltante: Producto = Producto(
            nombre = "Hawaiana",
            precio = 11990.0,
            ingredientes = mapOf("Queso mozzarella" to 250, "Piña" to 120),
            categoria = Categoria.PIZZA
        )

        val disponibilidad: Map<Producto, Boolean> =
            inventarioService.disponibilidad(listOf(cuatroQuesos, conIngredienteFaltante))

        assertEquals(mapOf(cuatroQuesos to true, conIngredienteFaltante to false), disponibilidad)
    }

    @Test
    fun disponibilidadEnVivoMarcaTrueLoQueAlcanzaYFalseLoQueNoEnLaPrimeraEmision() = runBlocking {
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(crearInventario()))
        val conIngredienteFaltante: Producto = Producto(
            nombre = "Hawaiana",
            precio = 11990.0,
            ingredientes = mapOf("Queso mozzarella" to 250, "Piña" to 120),
            categoria = Categoria.PIZZA
        )

        val primeraEmision: Map<Producto, Boolean> =
            inventarioService.disponibilidadEnVivo(flowOf(listOf(cuatroQuesos, conIngredienteFaltante))).first()

        assertEquals(mapOf(cuatroQuesos to true, conIngredienteFaltante to false), primeraEmision)
    }

    @Test
    fun disponibilidadEnVivoReflejaElCambioDeInventarioEnLaSiguienteEmision() = runBlocking {
        val inventarioRepository: InventarioRepositoryFalso = InventarioRepositoryFalso(crearInventario())
        val inventarioService: InventarioService = InventarioService(inventarioRepository)
        val disponibilidad: Flow<Map<Producto, Boolean>> =
            inventarioService.disponibilidadEnVivo(flowOf(listOf(cuatroQuesos)))

        val antesDelCambio: Map<Producto, Boolean> = disponibilidad.first()
        inventarioRepository.actualizar(mapOf("Queso azul" to 0))
        val despuesDelCambio: Map<Producto, Boolean> = disponibilidad.first()

        assertEquals(mapOf(cuatroQuesos to true), antesDelCambio)
        assertEquals(mapOf(cuatroQuesos to false), despuesDelCambio)
    }

    @Test
    fun devolverSumaLosIngredientesDeTodosLosItems() {
        val inventario: MutableMap<String, Int> = crearInventario()
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(inventario))
        val margarita: Producto = Producto(
            nombre = "Margarita",
            precio = 9990.0,
            ingredientes = mapOf("Queso mozzarella" to 200),
            categoria = Categoria.PIZZA
        )

        val devueltos: Map<String, Int> = inventarioService.devolver(
            listOf(
                ItemPedido(producto = cuatroQuesos, cantidad = 2),
                ItemPedido(producto = margarita, cantidad = 1)
            )
        )

        assertEquals(mapOf("Queso mozzarella" to 500, "Queso azul" to 120), devueltos)
        assertEquals(mapOf("Queso mozzarella" to 8500, "Queso azul" to 270), inventario)
    }

    @Test
    fun devolverConIngredienteInexistenteLanzaExcepcionSinModificarNada() {
        val inventario: MutableMap<String, Int> = crearInventario()
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(inventario))
        val conIngredienteInexistente: Producto = Producto(
            nombre = "Hawaiana",
            precio = 11990.0,
            ingredientes = mapOf("Queso mozzarella" to 250, "Piña" to 120),
            categoria = Categoria.PIZZA
        )

        assertFailsWith<IllegalArgumentException> {
            inventarioService.devolver(listOf(ItemPedido(producto = conIngredienteInexistente, cantidad = 1)))
        }

        assertEquals(crearInventario(), inventario)
    }

    @Test
    fun devolverQueDesbordaLanzaArithmeticExceptionSinModificarNada() {
        val inventario: MutableMap<String, Int> = mutableMapOf(
            "Queso mozzarella" to 8000,
            "Queso azul" to Int.MAX_VALUE - 10
        )
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(inventario))

        assertFailsWith<ArithmeticException> {
            inventarioService.devolver(listOf(ItemPedido(producto = cuatroQuesos, cantidad = 1)))
        }

        assertEquals(mapOf("Queso mozzarella" to 8000, "Queso azul" to Int.MAX_VALUE - 10), inventario)
    }

    @Test
    fun calcularIngredientesLoteConValoresQueDesbordanLanzaExcepcion() {
        val inventarioService: InventarioService = InventarioService(InventarioRepositoryFalso(crearInventario()))

        assertFailsWith<ArithmeticException> {
            inventarioService.calcularIngredientesLote(mapOf("Queso mozzarella" to Int.MAX_VALUE), 2)
        }
    }
}
