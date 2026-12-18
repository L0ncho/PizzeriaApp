package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.content.Context
import android.content.Intent
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla

/*
 * Navegación de la app: es el único lugar que crea intents explícitos entre Activities.
 */

/**
 * Abre la Activity de [pantalla] con un intent explícito. Cada sección se asocia con su Activity en un solo `when`,
 * que es exhaustivo: si se agrega una [Pantalla], el compilador obliga a indicar su Activity.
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

/** Abre la pantalla de entrada de [rol]: Inicio para el personal y Mis pedidos para el cliente. */
fun Activity.abrirSegunRol(rol: Rol) {
    val destino: Class<out Activity> = when (rol) {
        Rol.PERSONAL -> MainActivity::class.java
        Rol.CLIENTE -> ClienteActivity::class.java
    }
    startActivity(Intent(this, destino))
}

/** Abre el formulario para crear una cuenta de cliente. */
fun Activity.abrirRegistro() {
    startActivity(Intent(this, CrearCuentaActivity::class.java))
}

/** Abre la recuperación de contraseña. */
fun Activity.abrirRecuperacion() {
    startActivity(Intent(this, RecuperacionActivity::class.java))
}

/**
 * Vuelve al login y cierra esta Activity. Si el login ya está en la pila, cierra lo que tiene encima y lo reutiliza
 * (lo recibe en `onNewIntent`); si no, lo crea. Con [contrasenaRestablecida] el login muestra ese aviso.
 */
fun Activity.volverAlLogin(contrasenaRestablecida: Boolean = false) {
    val intent: Intent = Intent(this, LoginActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    if (contrasenaRestablecida) {
        intent.putExtra(LoginActivity.EXTRA_CONTRASENA_RESTABLECIDA, true)
    }
    startActivity(intent)
    finish()
}

/** Abre Mis pedidos en una pila nueva, sin el login ni el registro detrás. */
fun Activity.abrirClienteLimpiandoPila() {
    val intent: Intent = Intent(this, ClienteActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    startActivity(intent)
}

/**
 * Retorna el intent que abre la recuperación en el paso de restablecer, con [correo] y [codigo] ya escritos.
 * Si la recuperación ya está abierta, la reutiliza y la recibe en `onNewIntent`.
 */
fun Context.intentRecuperacionConCodigo(correo: String, codigo: String): Intent =
    Intent(this, RecuperacionActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra(RecuperacionActivity.EXTRA_CORREO, correo)
        .putExtra(RecuperacionActivity.EXTRA_CODIGO, codigo)
