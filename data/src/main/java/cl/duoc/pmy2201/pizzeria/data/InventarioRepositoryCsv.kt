package cl.duoc.pmy2201.pizzeria.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * [InventarioRepository] que lee `inventario.csv` (columnas `ingrediente;cantidad;unidad`) y mantiene el stock
 * en memoria. La unidad debe ser `g` o `unidades` y la cantidad un entero mayor o igual a 0; las filas inválidas
 * y los ingredientes repetidos se omiten y se informan en [erroresDeCarga].
 */
class InventarioRepositoryCsv(
    private val lectorCsv: LectorCsv = LectorCsv()
) : InventarioRepository {

    private var cargado: Boolean = false
    private var unidades: Map<String, String> = emptyMap()
    private var errores: List<String> = emptyList()

    private val _inventario: MutableStateFlow<Map<String, Int>> = MutableStateFlow(emptyMap())

    override val inventario: StateFlow<Map<String, Int>> = _inventario.asStateFlow()

    /**
     * Lee el archivo solo la primera vez. Es sincronizada porque la carga inicial puede pedirse desde dos hilos
     * a la vez (al iniciar la app y desde Inicio); así el archivo nunca se lee dos veces.
     */
    @Synchronized
    override fun cargar() {
        if (cargado) return
        val carga: CargaInventario = leerArchivo()
        unidades = carga.unidades
        errores = carga.errores
        _inventario.value = carga.inventario
        cargado = true
    }

    override fun actualizar(nuevasCantidades: Map<String, Int>) {
        _inventario.update { actual: Map<String, Int> -> actual + nuevasCantidades }
    }

    override fun unidadDe(ingrediente: String): String? = unidades[ingrediente]

    override fun erroresDeCarga(): List<String> = errores

    private fun leerArchivo(): CargaInventario {
        val resultado: ResultadoLectura = lectorCsv.leer(NOMBRE_ARCHIVO)
        val inventario: MutableMap<String, Int> = mutableMapOf()
        val unidades: MutableMap<String, String> = mutableMapOf()
        val errores: MutableList<String> = resultado.errores.toMutableList()

        resultado.filas.forEachIndexed { indice: Int, fila: List<String> ->
            val filaInventario: FilaInventario? = convertirFila(fila)
            when {
                filaInventario == null ->
                    errores.add("Fila ${indice + 1} inválida en $NOMBRE_ARCHIVO: ${fila.joinToString(";")}")
                inventario.containsKey(filaInventario.ingrediente) ->
                    errores.add("Ingrediente repetido ${filaInventario.ingrediente} en $NOMBRE_ARCHIVO (fila ${indice + 1})")
                else -> {
                    inventario[filaInventario.ingrediente] = filaInventario.cantidad
                    unidades[filaInventario.ingrediente] = filaInventario.unidad
                }
            }
        }

        return CargaInventario(inventario = inventario.toMap(), unidades = unidades.toMap(), errores = errores.toList())
    }

    private fun convertirFila(fila: List<String>): FilaInventario? {
        if (fila.size != CANTIDAD_COLUMNAS) return null

        val ingrediente: String = fila[0]
        val cantidad: Int? = fila[1].toIntOrNull()
        val unidad: String = fila[2]

        return if (ingrediente.isNotEmpty() && cantidad != null && cantidad >= 0 && unidad in UNIDADES_PERMITIDAS) {
            FilaInventario(ingrediente = ingrediente, cantidad = cantidad, unidad = unidad)
        } else {
            null
        }
    }

    private data class FilaInventario(
        val ingrediente: String,
        val cantidad: Int,
        val unidad: String
    )

    private data class CargaInventario(
        val inventario: Map<String, Int>,
        val unidades: Map<String, String>,
        val errores: List<String>
    )

    private companion object {
        const val NOMBRE_ARCHIVO: String = "inventario.csv"
        const val CANTIDAD_COLUMNAS: Int = 3
        val UNIDADES_PERMITIDAS: Set<String> = setOf("g", "unidades")
    }
}
