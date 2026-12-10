package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaPedidos
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PedidosViewModel

/**
 * Activity de Pedidos. Crea [PedidosViewModel] con [fabricaPedidosViewModel] y muestra [RutaPedidos].
 * Atrás vuelve a Inicio con [abrirPantalla]. Compartir un pedido llama a [compartirTexto] con su texto,
 * y usa como asunto la primera línea, que es el título con el número del pedido.
 */
class PedidosActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val contenedor: ContenedorDependencias = (application as PizzeriaApplication).contenedor
        val pedidosViewModel: PedidosViewModel by viewModels { fabricaPedidosViewModel(contenedor) }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaPedidos(
                    pedidosViewModel = pedidosViewModel,
                    onNavegar = this::abrirPantalla,
                    onAtras = { abrirPantalla(Pantalla.INICIO) },
                    onCompartir = { texto: String -> compartirTexto(asunto = texto.lines().first(), texto = texto) }
                )
            }
        }
    }
}
