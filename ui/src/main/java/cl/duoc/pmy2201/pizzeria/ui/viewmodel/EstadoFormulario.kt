package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.CampoPedido

/** Paso visible del formulario de Nuevo pedido. */
enum class PasoFormulario {
    /** Paso 1: nombre, teléfono, correo y dirección de entrega. */
    DATOS_CLIENTE,

    /** Paso 2: tamaño, pizzas, preferencias de entrega y registro. */
    ELEGIR_PIZZAS
}

/**
 * Estado del formulario de Nuevo pedido, tal como lo muestra la vista. Lo crea y reemplaza [RegistroViewModel].
 *
 * @property paso Paso visible.
 * @property nombre Nombre del cliente escrito en el formulario.
 * @property telefono Teléfono del cliente escrito en el formulario.
 * @property correo Correo del cliente escrito en el formulario.
 * @property direccion Dirección de entrega escrita en el formulario.
 * @property cantidades Cantidad elegida de cada pizza, solo las mayores que 0; las que dejan de estar disponibles
 * se quitan.
 * @property tamano Tamaño elegido para todas las pizzas del pedido.
 * @property notas Notas del pedido.
 * @property totalPizzas Suma de [cantidades].
 * @property camposConError Campos que deben mostrar su error.
 */
data class EstadoFormulario(
    val paso: PasoFormulario = PasoFormulario.DATOS_CLIENTE,
    val nombre: String = "",
    val telefono: String = "",
    val correo: String = "",
    val direccion: String = "",
    val cantidades: Map<Producto, Int> = emptyMap(),
    val tamano: TamanoPizza = TamanoPizza.MEDIANA,
    val notas: String = "",
    val totalPizzas: Int = 0,
    val camposConError: Set<CampoPedido> = emptySet()
)
