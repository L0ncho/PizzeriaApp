package cl.duoc.pmy2201.pizzeria.data

import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream

/**
 * Lee archivos CSV en UTF-8, separados por `;` y con encabezado.
 *
 * @param abrirArchivo Retorna el flujo del archivo con ese nombre, o null si no existe. Por defecto lo busca
 * en los resources del classpath; la app lo abre desde `assets`, porque `:data` no depende de Android.
 */
class LectorCsv(
    private val abrirArchivo: (String) -> InputStream? = { nombre: String ->
        LectorCsv::class.java.classLoader.getResourceAsStream(nombre)
    }
) {

    /**
     * Lee [nombreArchivo] y retorna sus filas sin el encabezado ni las líneas en blanco, con cada valor sin
     * espacios en los extremos. Quita el BOM si existe. No lanza excepciones: si el archivo no existe o no se
     * puede leer, retorna cero filas y el problema en [ResultadoLectura.errores].
     */
    fun leer(nombreArchivo: String): ResultadoLectura {
        val flujo: InputStream? = abrirArchivo(nombreArchivo)

        return if (flujo == null) {
            ResultadoLectura(
                filas = emptyList(),
                errores = listOf("No se encontró el archivo '$nombreArchivo'.")
            )
        } else {
            try {
                val contenido: String = flujo.bufferedReader(Charsets.UTF_8).use { lector: BufferedReader -> lector.readText() }
                val filas: List<List<String>> = contenido
                    .removePrefix(BOM)
                    .lines()
                    .filter { linea: String -> linea.isNotBlank() }
                    .drop(1)
                    .map { linea: String -> linea.split(SEPARADOR).map { valor: String -> valor.trim() } }
                ResultadoLectura(filas = filas, errores = emptyList())
            } catch (excepcion: IOException) {
                ResultadoLectura(
                    filas = emptyList(),
                    errores = listOf("Error al leer el archivo '$nombreArchivo': ${excepcion.message}")
                )
            }
        }
    }

    private companion object {
        const val BOM: String = "\uFEFF"
        const val SEPARADOR: String = ";"
    }
}
