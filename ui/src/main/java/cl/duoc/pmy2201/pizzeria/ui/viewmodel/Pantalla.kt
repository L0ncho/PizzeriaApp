package cl.duoc.pmy2201.pizzeria.ui.viewmodel

/**
 * Secciones de la app entre las que navega el operador.
 * Cada sección se muestra en su propia Activity, así que la sección actual no se guarda en ningún ViewModel:
 * la define la Activity que está al frente. La interfaz avisa la sección elegida y la app abre su Activity.
 */
enum class Pantalla {

    /** Pantalla de inicio. */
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
