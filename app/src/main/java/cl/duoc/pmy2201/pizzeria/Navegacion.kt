package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.content.Intent
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla

/**
 * Abre la Activity de [pantalla] con un intent explícito. Es el único lugar de la app que crea intents
 * explícitos, así cada sección se asocia con su Activity en un solo `when`, que es exhaustivo: si se agrega
 * una [Pantalla], el compilador obliga a indicar su Activity.
 *
 * El intent lleva [Intent.FLAG_ACTIVITY_REORDER_TO_FRONT]: si la Activity de la sección ya está abierta,
 * Android la trae al frente en vez de crear otra instancia. Así no se apilan secciones duplicadas al navegar
 * varias veces y cada sección conserva su estado, por ejemplo el borrador del formulario de Nuevo pedido.
 * Si la sección no estaba abierta, se crea normalmente.
 */
fun Activity.abrirPantalla(pantalla: Pantalla) {
    val destino: Class<out Activity> = when (pantalla) {
        Pantalla.INICIO -> MainActivity::class.java
        Pantalla.NUEVO_PEDIDO -> NuevoPedidoActivity::class.java
        Pantalla.PEDIDOS -> PedidosActivity::class.java
        Pantalla.CLIENTES -> ClientesActivity::class.java
        Pantalla.REPARTIDORES -> RepartidoresActivity::class.java
        Pantalla.PRODUCTOS -> ProductosActivity::class.java
    }
    val intent: Intent = Intent(this, destino).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
    startActivity(intent)
}
