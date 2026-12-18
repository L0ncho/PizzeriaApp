package cl.duoc.pmy2201.pizzeria

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaPedidos
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PedidosViewModel
import cl.duoc.pmy2201.pizzeria.util.idPedidoDesdeEnlace

/**
 * Activity de Pedidos. Crea [PedidosViewModel] con [fabricaPedidosViewModel] y muestra [RutaPedidos].
 * Atrás vuelve a Inicio con [abrirPantalla]. Compartir un pedido llama a [compartirTexto] con su texto,
 * y usa como asunto la primera línea, que es el título con el número del pedido.
 * Exige una sesión del personal ([exigirRol]); "Cerrar sesión" del menú llama a [cerrarSesion].
 *
 * También se abre desde un enlace externo `pizzeria://pedido/{id}` (ver el intent filter del manifest); sin sesión
 * del personal el enlace lleva al login.
 * Si el intent tiene la acción [Intent.ACTION_VIEW], el id se obtiene con [idPedidoDesdeEnlace] y se pasa a
 * [PedidosViewModel.destacar], que destaca el pedido o informa que no se encontró. El intent se revisa en:
 * - [onCreate], solo si `savedInstanceState` es null: al girar la pantalla la Activity se recrea con el mismo
 *   intent, y el pedido destacado ya está en el ViewModel, así no se repite ni se vuelve a mostrar el mensaje.
 * - [onNewIntent], cuando la Activity ya existe y recibe otro intent; [setIntent] lo guarda como el actual.
 *
 * Los intents de la navegación interna ([abrirPantalla]) no tienen acción VIEW, así que se ignoran.
 *
 * Cuando un pedido sale a reparto, [PedidosViewModel.repartoPorIniciar] publica su id: la Activity inicia
 * [EntregaService] con `ContextCompat.startForegroundService` y llama a [PedidosViewModel.repartoIniciado],
 * así el reparto no se inicia de nuevo al girar la pantalla.
 */
class PedidosActivity : ComponentActivity() {

    private val pedidosViewModel: PedidosViewModel by viewModels {
        fabricaPedidosViewModel((application as PizzeriaApplication).contenedor)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirRol(Rol.PERSONAL)) return
        if (savedInstanceState == null) {
            mostrarEnlace(intent)
        }
        pedidosViewModel.repartoPorIniciar.observe(this) { idPedido: Int? ->
            if (idPedido != null) {
                ContextCompat.startForegroundService(this, EntregaService.crearIntent(this, idPedido))
                pedidosViewModel.repartoIniciado()
            }
        }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaPedidos(
                    pedidosViewModel = pedidosViewModel,
                    onNavegar = this::abrirPantalla,
                    onAtras = { abrirPantalla(Pantalla.INICIO) },
                    onCerrarSesion = this::cerrarSesion,
                    onCompartir = { texto: String -> compartirTexto(asunto = texto.lines().first(), texto = texto) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        mostrarEnlace(intent)
    }

    /** Si [intent] viene de un enlace (acción VIEW), destaca el pedido indicado en su dirección. */
    private fun mostrarEnlace(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) {
            pedidosViewModel.destacar(idPedidoDesdeEnlace(intent.dataString))
        }
    }
}
