package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.PantallaMisPedidos

/**
 * Activity del cliente con sesión iniciada: muestra [PantallaMisPedidos]. Por ahora no tiene ViewModel;
 * sus pedidos se agregan en otra sección.
 */
class ClienteActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                PantallaMisPedidos()
            }
        }
    }
}
