package cl.duoc.pmy2201.pizzeria.ui.viewmodel

/**
 * Pantallas de la app entre las que navega el operador.
 * La pantalla actual se guarda en [cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel] para que sobreviva a la rotación.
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

    /** Productos de la carta. */
    PRODUCTOS
}
