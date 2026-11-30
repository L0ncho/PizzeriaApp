package cl.duoc.pmy2201.pizzeria.ui

/**
 * Etapas de la carga inicial de [PedidosViewModel], en el orden en que ocurren.
 * Permiten mostrar al operador en qué parte va la carga mientras se espera.
 */
enum class EtapaCarga {

    /** Se leen los productos, el inventario y los repartidores, junto con sus errores de carga. */
    CARGANDO_DATOS,

    /** Se calcula la disponibilidad de cada producto y el resumen del día. */
    GENERANDO_RESUMEN,

    /** La carga terminó y los datos ya están publicados. */
    LISTA
}
