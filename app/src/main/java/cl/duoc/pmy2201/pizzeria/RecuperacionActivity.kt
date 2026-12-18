package cl.duoc.pmy2201.pizzeria

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaRecuperacion
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CodigoParaNotificar
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RecuperacionViewModel
import cl.duoc.pmy2201.pizzeria.ui.R as UiR

/**
 * Activity de recuperación de contraseña. Crea [RecuperacionViewModel] con [fabricaRecuperacionViewModel]
 * y muestra [RutaRecuperacion].
 *
 * - Cuando [RecuperacionViewModel.codigoPorNotificar] publica un código, lo entrega con
 *   [notificarCodigoRecuperacion] y llama a [RecuperacionViewModel.codigoNotificado].
 * - Si llega con [EXTRA_CORREO] y [EXTRA_CODIGO] (al tocar la notificación, ver [intentRecuperacionConCodigo]),
 *   llama a [RecuperacionViewModel.abrirConCodigo]. Se revisa en [onCreate] solo si `savedInstanceState` es null,
 *   para no borrar lo escrito al girar la pantalla, y en [onNewIntent].
 * - Al restablecer la contraseña vuelve al login con [volverAlLogin] y el aviso de contraseña restablecida.
 * - Si falta el permiso de notificaciones, al abrirse muestra un Toast. Se avisa al abrir y no al pedir el código
 *   para que el aviso no revele si el correo tiene cuenta.
 */
class RecuperacionActivity : ComponentActivity() {

    private val recuperacionViewModel: RecuperacionViewModel by viewModels {
        fabricaRecuperacionViewModel((application as PizzeriaApplication).contenedor)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            abrirConCodigoDe(intent)
            if (!tienePermisoNotificaciones()) {
                Toast.makeText(this, UiR.string.aviso_activar_notificaciones_codigo, Toast.LENGTH_LONG).show()
            }
        }
        recuperacionViewModel.codigoPorNotificar.observe(this) { codigo: CodigoParaNotificar? ->
            if (codigo != null) {
                notificarCodigoRecuperacion(codigo)
                recuperacionViewModel.codigoNotificado()
            }
        }
        recuperacionViewModel.contrasenaRestablecida.observe(this) { restablecida: Boolean ->
            if (restablecida) {
                recuperacionViewModel.restablecimientoAtendido()
                volverAlLogin(contrasenaRestablecida = true)
            }
        }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaRecuperacion(
                    recuperacionViewModel = recuperacionViewModel,
                    onVolverAlLogin = { volverAlLogin() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        abrirConCodigoDe(intent)
    }

    /** Si [intent] trae correo y código, pasa a restablecer con ambos escritos. */
    private fun abrirConCodigoDe(intent: Intent) {
        val correo: String? = intent.getStringExtra(EXTRA_CORREO)
        val codigo: String? = intent.getStringExtra(EXTRA_CODIGO)
        if (correo != null && codigo != null) {
            recuperacionViewModel.abrirConCodigo(correo = correo, codigo = codigo)
        }
    }

    companion object {
        /** Extra con el correo de la cuenta cuyo código se notificó. */
        const val EXTRA_CORREO: String = "cl.duoc.pmy2201.pizzeria.extra.CORREO"

        /** Extra con el código de recuperación notificado. */
        const val EXTRA_CODIGO: String = "cl.duoc.pmy2201.pizzeria.extra.CODIGO"
    }
}
