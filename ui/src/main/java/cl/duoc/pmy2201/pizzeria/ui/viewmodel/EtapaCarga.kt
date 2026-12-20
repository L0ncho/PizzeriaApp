package cl.duoc.pmy2201.pizzeria.ui.viewmodel

/** Etapas de la carga inicial de [MainViewModel], en el orden en que ocurren; Inicio muestra el mensaje de cada una. */
enum class EtapaCarga {

    /** Se leen los productos, el inventario y los repartidores, junto con sus errores de carga. */
    CARGANDO_DATOS,

    /**
     * Sin trabajo propio, porque el resumen sale de los repositorios: solo mantiene su duración mínima
     * para que la carga se vea en dos pasos.
     */
    GENERANDO_RESUMEN,

    /** La carga terminó: se muestra el contenido y se habilita el menú. */
    LISTA
}
