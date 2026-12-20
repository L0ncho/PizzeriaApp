package cl.duoc.pmy2201.pizzeria.service

/** Resultado de [InventarioService.verificar]; verificar nunca modifica el inventario. */
sealed class ResultadoVerificacion {

    /** Hay ingredientes suficientes para todo el pedido. */
    object Disponible : ResultadoVerificacion()

    /**
     * Faltan ingredientes.
     *
     * @property faltantes Ingrediente → cantidad que falta; si no está en el inventario, falta todo lo necesario.
     */
    data class Insuficiente(val faltantes: Map<String, Int>) : ResultadoVerificacion() {

        /** Nombres de los ingredientes que faltan. */
        val ingredientesFaltantes: Set<String>
            get() = faltantes.keys
    }
}
