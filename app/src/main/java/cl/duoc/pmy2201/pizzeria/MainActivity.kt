package cl.duoc.pmy2201.pizzeria

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaInicio
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/**
 * Activity de Inicio y punto de entrada de la app. Obtiene el [ContenedorDependencias] desde
 * [PizzeriaApplication], crea [MainViewModel] con [fabricaMainViewModel] y muestra [RutaInicio].
 * No tiene lógica propia: solo conecta el ViewModel con la interfaz del módulo `:ui`.
 *
 * Las demás secciones se abren con [abrirPantalla]. Atrás en Inicio cierra todas las Activities de la app
 * con [finishAffinity], para salir aunque haya otras secciones abiertas detrás.
 *
 * El contenedor vive en la Application y no en la Activity porque la Activity se recrea al rotar: si lo creara
 * ella, cada rotación armaría repositorios nuevos. En la Application se crea una sola vez, sobrevive a la rotación
 * y así todas las Activities y ViewModels usan los mismos repositorios.
 *
 * En API 33+ las notificaciones necesitan el permiso [Manifest.permission.POST_NOTIFICATIONS]. Si no está concedido,
 * se pide al abrir Inicio (no al girar la pantalla, para no repetir el diálogo). Si se rechaza, un Toast avisa que
 * las notificaciones están desactivadas; los repartos de [EntregaService] se completan igual.
 */
class MainActivity : ComponentActivity() {

    private val solicitarNotificaciones: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido: Boolean ->
            if (!concedido) {
                Toast.makeText(this, UiR.string.aviso_notificaciones_desactivadas, Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val contenedor: ContenedorDependencias = (application as PizzeriaApplication).contenedor
        val mainViewModel: MainViewModel by viewModels { fabricaMainViewModel(contenedor) }

        if (savedInstanceState == null) {
            pedirPermisoNotificaciones()
        }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaInicio(
                    mainViewModel = mainViewModel,
                    onNavegar = this::abrirPantalla,
                    onAtras = this::finishAffinity
                )
            }
        }
    }

    /** En API 33+, pide [Manifest.permission.POST_NOTIFICATIONS] si todavía no está concedido. */
    private fun pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            solicitarNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
