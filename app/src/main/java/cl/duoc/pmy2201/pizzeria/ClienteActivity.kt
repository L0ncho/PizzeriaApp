package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaMisPedidos
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MisPedidosViewModel

/**
 * Activity del cliente con sesión iniciada. Crea [MisPedidosViewModel] con [fabricaMisPedidosViewModel] y muestra
 * [RutaMisPedidos], con sus pedidos en curso y anteriores.
 * Exige una sesión de cliente ([exigirRol]); el botón "Cerrar sesión" llama a [cerrarSesion].
 * Al abrirse por primera vez (sin estado guardado, así no se repite al rotar) notifica la promoción vigente.
 */
class ClienteActivity : ComponentActivity() {

    private val misPedidosViewModel: MisPedidosViewModel by viewModels {
        fabricaMisPedidosViewModel((application as PizzeriaApplication).contenedor)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirRol(Rol.CLIENTE)) return
        if (savedInstanceState == null) notificarPromocion()
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaMisPedidos(misPedidosViewModel = misPedidosViewModel, onCerrarSesion = this::cerrarSesion)
            }
        }
    }
}
