package cl.duoc.pmy2201.pizzeria

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaLogin
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.LoginViewModel
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/**
 * Activity de login y punto de entrada de la app. Crea [LoginViewModel] con [fabricaLoginViewModel] y muestra
 * [RutaLogin]. Si al abrirse ya hay una sesión iniciada, abre la pantalla de su rol con [abrirSegunRol] sin mostrar
 * el login. Cuando [LoginViewModel.cuentaIngresada] publica una cuenta, hace lo mismo, llama a
 * [LoginViewModel.ingresoAtendido] y se cierra, para que Atrás no vuelva al login.
 *
 * Si llega con [EXTRA_CONTRASENA_RESTABLECIDA] (en [onCreate] o en [onNewIntent], ver [volverAlLogin]),
 * muestra el aviso de contraseña actualizada.
 *
 * En API 33+ pide el permiso [Manifest.permission.POST_NOTIFICATIONS] al abrirse (no al girar la pantalla); si se
 * rechaza, un Toast avisa que las notificaciones están desactivadas.
 */
class LoginActivity : ComponentActivity() {

    private val loginViewModel: LoginViewModel by viewModels {
        fabricaLoginViewModel((application as PizzeriaApplication).contenedor)
    }

    private val solicitarNotificaciones: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido: Boolean ->
            if (!concedido) {
                Toast.makeText(this, UiR.string.aviso_notificaciones_desactivadas, Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sesion: Cuenta? = (application as PizzeriaApplication).contenedor.sesionRepository.sesion.value
        if (sesion != null) {
            abrirSegunRol(sesion.rol)
            finish()
            return
        }

        if (savedInstanceState == null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !tienePermisoNotificaciones()) {
                solicitarNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            revisarContrasenaRestablecida(intent)
        }
        loginViewModel.cuentaIngresada.observe(this) { cuenta: Cuenta? ->
            if (cuenta != null) {
                abrirSegunRol(cuenta.rol)
                loginViewModel.ingresoAtendido()
                finish()
            }
        }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaLogin(
                    loginViewModel = loginViewModel,
                    onIrARegistro = this::abrirRegistro,
                    onIrARecuperar = this::abrirRecuperacion
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        revisarContrasenaRestablecida(intent)
    }

    /** Si [intent] trae [EXTRA_CONTRASENA_RESTABLECIDA], muestra el aviso de contraseña actualizada. */
    private fun revisarContrasenaRestablecida(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_CONTRASENA_RESTABLECIDA, false)) {
            loginViewModel.avisarContrasenaRestablecida()
        }
    }

    companion object {
        /** Extra que indica que se acaba de restablecer la contraseña. */
        const val EXTRA_CONTRASENA_RESTABLECIDA: String = "cl.duoc.pmy2201.pizzeria.extra.CONTRASENA_RESTABLECIDA"
    }
}
