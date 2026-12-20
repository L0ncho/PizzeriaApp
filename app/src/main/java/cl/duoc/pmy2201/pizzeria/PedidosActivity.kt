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
 * Activity de Pedidos. Crea [PedidosViewModel] con [fabricaPedidosViewModel] y muestra [RutaPedidos]. Exige una
 * sesión del personal ([exigirRol]); Atrás vuelve a Inicio y "Cerrar sesión" llama a [cerrarSesion]. Compartir usa
 * [compartirTexto] con la primera línea del texto (el título con el número) como asunto.
 *
 * Está exportada para recibir el enlace `pizzeria://pedido/{id}` (intent filter del manifest); sin sesión del
 * personal, el enlace lleva al login. Un intent con [Intent.ACTION_VIEW] destaca el pedido con
 * [PedidosViewModel.destacar]; los de la navegación interna no tienen esa acción. Se revisa en [onCreate] solo
 * si `savedInstanceState` es null, para no repetir el mensaje al girar, y en [onNewIntent].
 *
 * Cuando [PedidosViewModel.repartoPorIniciar] publica un id, inicia [EntregaService] en primer plano y llama a
 * [PedidosViewModel.repartoIniciado], para no iniciarlo de nuevo al girar.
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
