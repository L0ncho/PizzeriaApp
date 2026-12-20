package cl.duoc.pmy2201.pizzeria.ui

import cl.duoc.pmy2201.pizzeria.data.CuentaRepository
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [ProductoRepository] falso para pruebas, con los [productosIniciales] que recibe y sin errores de carga.
 *
 * @param vacioHastaCargar Si es true, [productos] parte vacío y recibe [productosIniciales] al llamar a [cargar],
 * como `ProductoRepositoryCsv`. Por defecto es false y los productos están listos desde el constructor.
 */
class ProductoRepositoryFalso(
    private val productosIniciales: List<Producto>,
    private val vacioHastaCargar: Boolean = false
) : ProductoRepository {

    private val _productos: MutableStateFlow<List<Producto>> =
        MutableStateFlow(if (vacioHastaCargar) emptyList() else productosIniciales)

    override val productos: StateFlow<List<Producto>> = _productos.asStateFlow()

    /** Publica [productosIniciales] si [vacioHastaCargar] es true; si no, no hace nada porque ya están listos. */
    override fun cargar() {
        if (vacioHastaCargar) {
            _productos.value = productosIniciales
        }
    }

    override fun erroresDeCarga(): List<String> = emptyList()
}

/**
 * [InventarioRepository] falso para pruebas, sin archivo CSV.
 * Aplica cada cambio sobre [existencias], el mapa que recibe, y publica una copia en [inventario].
 * Todo ingrediente existente usa la unidad "g".
 */
class InventarioRepositoryFalso(
    private val existencias: MutableMap<String, Int>
) : InventarioRepository {

    private val _inventario: MutableStateFlow<Map<String, Int>> = MutableStateFlow(existencias.toMap())

    override val inventario: StateFlow<Map<String, Int>> = _inventario.asStateFlow()

    /** No hace nada: el inventario ya viene listo en [existencias]. */
    override fun cargar() {}

    override fun actualizar(nuevasCantidades: Map<String, Int>) {
        existencias.putAll(nuevasCantidades)
        _inventario.value = existencias.toMap()
    }

    override fun unidadDe(ingrediente: String): String? = if (existencias.containsKey(ingrediente)) "g" else null

    override fun erroresDeCarga(): List<String> = emptyList()
}

/**
 * [RepartidorRepository] falso para pruebas, sin errores de carga. Publica [repartidoresIniciales] en
 * [repartidores] desde el constructor; cada cambio de disponibilidad reemplaza al repartidor por su copia.
 */
class RepartidorRepositoryFalso(
    repartidoresIniciales: List<Repartidor>
) : RepartidorRepository {

    private val _repartidores: MutableStateFlow<List<Repartidor>> = MutableStateFlow(repartidoresIniciales)

    override val repartidores: StateFlow<List<Repartidor>> = _repartidores.asStateFlow()

    /** No hace nada: los repartidores ya vienen listos desde el constructor. */
    override fun cargar() {}

    override fun erroresDeCarga(): List<String> = emptyList()

    override fun cambiarDisponibilidad(id: Int, disponible: Boolean) {
        _repartidores.value = _repartidores.value.map { repartidor: Repartidor ->
            if (repartidor.id == id) repartidor.copiar(disponible = disponible) else repartidor
        }
    }
}

/**
 * [PedidoRepository] falso para pruebas que guarda en memoria como [PedidoRepositoryEnMemoria], pero cuyo
 * [reemplazar] siempre lanza [IllegalStateException]; así el servicio lanza al avanzar o cancelar un pedido.
 */
class PedidoRepositoryQueFallaFalso : PedidoRepository by PedidoRepositoryEnMemoria(capacidad = 100) {

    override fun reemplazar(pedido: Pedido) {
        throw IllegalStateException("Fallo simulado al guardar el pedido ${pedido.idPedido}.")
    }
}

/**
 * [CuentaRepository] falso para pruebas, sin persistencia: guarda las cuentas en un mapa por correo.
 */
class CuentaRepositoryFalso : CuentaRepository {

    private val cuentas: MutableMap<String, Cuenta> = mutableMapOf()

    override fun buscar(correo: String): Cuenta? = cuentas[correo]

    override fun guardar(cuenta: Cuenta) {
        cuentas[cuenta.correo] = cuenta
    }

    override fun existeCuentaCon(rol: Rol): Boolean = cuentas.values.any { cuenta: Cuenta -> cuenta.rol == rol }
}
