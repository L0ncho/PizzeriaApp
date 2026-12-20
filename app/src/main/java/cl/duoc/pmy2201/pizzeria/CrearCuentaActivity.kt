package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaCrearCuenta
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CrearCuentaViewModel

/**
 * Activity para crear una cuenta de cliente. Crea [CrearCuentaViewModel] con [fabricaCrearCuentaViewModel]
 * y muestra [RutaCrearCuenta]. Con la cuenta creada (y su sesión iniciada) abre Mis pedidos con
 * [abrirClienteLimpiandoPila], sin el login ni el registro detrás. "Ya tengo cuenta" vuelve al login.
 */
class CrearCuentaActivity : ComponentActivity() {

    private val crearCuentaViewModel: CrearCuentaViewModel by viewModels {
        fabricaCrearCuentaViewModel((application as PizzeriaApplication).contenedor)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        crearCuentaViewModel.cuentaCreada.observe(this) { creada: Boolean ->
            if (creada) {
                crearCuentaViewModel.creacionAtendida()
                abrirClienteLimpiandoPila()
            }
        }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaCrearCuenta(
                    crearCuentaViewModel = crearCuentaViewModel,
                    onVolverAlLogin = { volverAlLogin() }
                )
            }
        }
    }
}
