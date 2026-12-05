package cl.duoc.pmy2201.pizzeria.ui.viewmodel

/**
 * Etapas de la carga inicial de [cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel], en el orden en que ocurren.
 * Permiten mostrar al operador en qué parte va la carga mientras se espera.
 */
enum class EtapaCarga {

    /** Se leen los productos, el inventario y los repartidores, junto con sus errores de carga. */
    CARGANDO_DATOS,

    /**
     * Los datos ya están en memoria y el resumen del día se deriva de los repositorios, así que no hay trabajo
     * pendiente: la etapa mantiene su duración mínima para que el operador vea la carga en dos pasos.
     */
    GENERANDO_RESUMEN,

    /** La carga terminó y los datos ya están publicados. */
    LISTA
}
