package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaProductos
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ConsultaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla

/**
 * Activity de Productos. Crea [ConsultaViewModel] con [fabricaConsultaViewModel] y muestra [RutaProductos].
 * Atrás vuelve a Inicio con [abrirPantalla].
 */
class ProductosActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val contenedor: ContenedorDependencias = (application as PizzeriaApplication).contenedor
        val consultaViewModel: ConsultaViewModel by viewModels { fabricaConsultaViewModel(contenedor) }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaProductos(
                    consultaViewModel = consultaViewModel,
                    onNavegar = this::abrirPantalla,
                    onAtras = { abrirPantalla(Pantalla.INICIO) }
                )
            }
        }
    }
}
