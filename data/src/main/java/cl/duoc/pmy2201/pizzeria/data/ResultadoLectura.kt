package cl.duoc.pmy2201.pizzeria.data

/**
 * Resultado de leer un archivo CSV con [LectorCsv].
 *
 * @property filas Filas de datos, sin el encabezado, cada una como lista de valores.
 * @property errores Problemas encontrados al leer el archivo.
 */
data class ResultadoLectura(
    val filas: List<List<String>>,
    val errores: List<String>
)
