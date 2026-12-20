package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaInicio
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel

/**
 * Activity de Inicio del personal; la abre [LoginActivity] con [abrirSegunRol]. Crea [MainViewModel] con
 * [fabricaMainViewModel] y muestra [RutaInicio]. Exige una sesión del personal ([exigirRol]); "Cerrar sesión"
 * llama a [cerrarSesion]. Las secciones se abren con [abrirPantalla], y Atrás cierra todas las Activities de la app
 * con [finishAffinity], aunque haya secciones abiertas detrás.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirRol(Rol.PERSONAL)) return
        val contenedor: ContenedorDependencias = (application as PizzeriaApplication).contenedor
        val mainViewModel: MainViewModel by viewModels { fabricaMainViewModel(contenedor) }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaInicio(
                    mainViewModel = mainViewModel,
                    onNavegar = this::abrirPantalla,
                    onAtras = this::finishAffinity,
                    onCerrarSesion = this::cerrarSesion
                )
            }
        }
    }
}
