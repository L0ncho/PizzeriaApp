package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * [RepartidorRepository] que lee `repartidores.csv` (`id;nombre;telefono;disponible;distanciaKm`) y los mantiene
 * en memoria. El id debe ser mayor que 0, `disponible` es `true` o `false` y la distancia, mayor o igual a 0.
 * El teléfono se normaliza si se puede. Las filas inválidas se omiten y se informan en [erroresDeCarga].
 */
class RepartidorRepositoryCsv(
    private val lectorCsv: LectorCsv = LectorCsv()
) : RepartidorRepository {

    private var cargado: Boolean = false
    private var errores: List<String> = emptyList()

    private val _repartidores: MutableStateFlow<List<Repartidor>> = MutableStateFlow(emptyList())

    override val repartidores: StateFlow<List<Repartidor>> = _repartidores.asStateFlow()

    /**
     * Lee el archivo solo la primera vez. Es sincronizada porque la carga inicial puede pedirse desde dos hilos
     * a la vez (al iniciar la app y desde Inicio); así el archivo nunca se lee dos veces.
     */
    @Synchronized
    override fun cargar() {
        if (cargado) return
        val carga: CargaRepartidores = leerArchivo()
        errores = carga.errores
        _repartidores.value = carga.repartidores
        cargado = true
    }

    override fun erroresDeCarga(): List<String> = errores

    override fun cambiarDisponibilidad(id: Int, disponible: Boolean) {
        _repartidores.update { actuales: List<Repartidor> ->
            actuales.map { repartidor: Repartidor ->
                if (repartidor.id == id) repartidor.copiar(disponible = disponible) else repartidor
            }
        }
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
