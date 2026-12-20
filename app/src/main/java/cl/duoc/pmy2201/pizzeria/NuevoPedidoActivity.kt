package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaNuevoPedido
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RegistroViewModel

/**
 * Activity de Nuevo pedido. Crea [RegistroViewModel] con [fabricaRegistroViewModel] y muestra [RutaNuevoPedido].
 * Atrás abre Inicio con [abrirPantalla] sin cerrar esta Activity, así al volver se conserva el borrador.
 * Exige una sesión del personal ([exigirRol]); "Cerrar sesión" del menú llama a [cerrarSesion].
 */
class NuevoPedidoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirRol(Rol.PERSONAL)) return
        val contenedor: ContenedorDependencias = (application as PizzeriaApplication).contenedor
        val registroViewModel: RegistroViewModel by viewModels { fabricaRegistroViewModel(contenedor) }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaNuevoPedido(
                    registroViewModel = registroViewModel,
                    onNavegar = this::abrirPantalla,
                    onAtras = { abrirPantalla(Pantalla.INICIO) },
                    onCerrarSesion = this::cerrarSesion
                )
            }
        }
    }
}
