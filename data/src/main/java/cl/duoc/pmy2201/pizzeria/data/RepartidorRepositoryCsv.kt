package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono

/**
 * Repositorio de repartidores que lee `repartidores.csv` una sola vez, al llamar a [cargar],
 * y mantiene los datos en memoria.
 */
class RepartidorRepositoryCsv(
    private val lectorCsv: LectorCsv = LectorCsv()
) : RepartidorRepository {

    private var cargado: Boolean = false
    private var repartidores: List<Repartidor> = emptyList()
    private var errores: List<String> = emptyList()

    /**
     * Lee el archivo la primera vez. Es sincronizada porque se llama desde un hilo de fondo
     * y más de un ViewModel puede pedir la carga; así el archivo nunca se lee dos veces.
     */
    @Synchronized
    override fun cargar() {
        if (cargado) return
        val carga: CargaRepartidores = leerArchivo()
        repartidores = carga.repartidores
        errores = carga.errores
        cargado = true
    }

    override fun obtenerTodos(): List<Repartidor> = repartidores

    override fun erroresDeCarga(): List<String> = errores

    override fun cambiarDisponibilidad(id: Int, disponible: Boolean) {
        repartidores.find { repartidor: Repartidor -> repartidor.id == id }?.disponible = disponible
    }

    private fun leerArchivo(): CargaRepartidores {
        val resultado: ResultadoLectura = lectorCsv.leer(NOMBRE_ARCHIVO)
        val repartidores: MutableList<Repartidor> = mutableListOf()
        val errores: MutableList<String> = resultado.errores.toMutableList()

        resultado.filas.forEachIndexed { indice: Int, fila: List<String> ->
            val repartidor: Repartidor? = convertirFila(fila)
            if (repartidor != null) {
                repartidores.add(repartidor)
            } else {
                errores.add("Fila ${indice + 1} inválida en $NOMBRE_ARCHIVO: ${fila.joinToString(";")}")
            }
        }

        return CargaRepartidores(repartidores = repartidores.toList(), errores = errores.toList())
    }

    private fun convertirFila(fila: List<String>): Repartidor? {
        if (fila.size != CANTIDAD_COLUMNAS) return null

        val id: Int? = fila[0].toIntOrNull()
        val nombre: String = fila[1]
        val telefono: String = normalizarTelefono(fila[2]) ?: fila[2]
        val disponible: Boolean? = fila[3].toBooleanStrictOrNull()
        val distanciaKm: Double? = fila[4].toDoubleOrNull()

        return if (
            id != null && id > 0 &&
            nombre.isNotEmpty() &&
            disponible != null &&
            distanciaKm != null && distanciaKm >= 0
        ) {
            Repartidor(
                id = id,
                nombre = nombre,
                telefono = telefono,
                disponible = disponible,
                distanciaKm = distanciaKm
            )
        } else {
            null
        }
    }

    private data class CargaRepartidores(
        val repartidores: List<Repartidor>,
        val errores: List<String>
    )

    private companion object {
        const val NOMBRE_ARCHIVO: String = "repartidores.csv"
        const val CANTIDAD_COLUMNAS: Int = 5
    }
}
