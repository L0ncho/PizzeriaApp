package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.PantallaMisPedidos

/**
 * Activity del cliente con sesión iniciada: muestra [PantallaMisPedidos]. Por ahora no tiene ViewModel;
 * sus pedidos se agregan en otra sección.
 * Exige una sesión de cliente ([exigirRol]); el botón "Cerrar sesión" llama a [cerrarSesion].
 */
class ClienteActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirRol(Rol.CLIENTE)) return
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                PantallaMisPedidos(onCerrarSesion = this::cerrarSesion)
            }
        }
    }
}
