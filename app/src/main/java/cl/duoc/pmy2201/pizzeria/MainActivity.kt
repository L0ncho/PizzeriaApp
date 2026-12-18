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
 * Activity de Inicio del personal; la abre [LoginActivity] con [abrirSegunRol]. Obtiene el [ContenedorDependencias]
 * desde [PizzeriaApplication], crea [MainViewModel] con [fabricaMainViewModel] y muestra [RutaInicio].
 * No tiene lógica propia: solo conecta el ViewModel con la interfaz del módulo `:ui`.
 * Exige una sesión del personal ([exigirRol]); "Cerrar sesión" del menú llama a [cerrarSesion].
 *
 * Las demás secciones se abren con [abrirPantalla]. Atrás en Inicio cierra todas las Activities de la app
 * con [finishAffinity], para salir aunque haya otras secciones abiertas detrás.
 *
 * El contenedor vive en la Application y no en la Activity porque la Activity se recrea al rotar: si lo creara
 * ella, cada rotación armaría repositorios nuevos. En la Application se crea una sola vez, sobrevive a la rotación
 * y así todas las Activities y ViewModels usan los mismos repositorios.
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
