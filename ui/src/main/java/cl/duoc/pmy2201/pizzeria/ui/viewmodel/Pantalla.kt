package cl.duoc.pmy2201.pizzeria.ui.viewmodel

/**
 * Secciones del operador, cada una en su propia Activity. La interfaz avisa la sección elegida y `:app`
 * abre su Activity; la sección actual no se guarda en ningún ViewModel.
 */
enum class Pantalla {

    /** Inicio: resumen del día, accesos directos y avisos de carga. */
    INICIO,

    /** Formulario para registrar un pedido nuevo. */
    NUEVO_PEDIDO,

    /** Pedidos registrados en el día. */
    PEDIDOS,

    /** Clientes registrados en el día. */
    CLIENTES,

    /** Repartidores, si están disponibles y el pedido que llevan. */
    REPARTIDORES,

    /** Productos de la carta. */
    PRODUCTOS
}
