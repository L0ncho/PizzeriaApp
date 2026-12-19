package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.view.RutaClientes
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ClientesViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ConsultaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla

/**
 * Activity de Clientes. Crea [ConsultaViewModel] con [fabricaConsultaViewModel] y muestra [RutaClientes].
 * Declara también [ClientesViewModel] con [fabricaClientesViewModel], que se crea al usarlo por primera vez.
 * Atrás vuelve a Inicio con [abrirPantalla].
 * Exige una sesión del personal ([exigirRol]); "Cerrar sesión" del menú llama a [cerrarSesion].
 */
class ClientesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirRol(Rol.PERSONAL)) return
        val contenedor: ContenedorDependencias = (application as PizzeriaApplication).contenedor
        val consultaViewModel: ConsultaViewModel by viewModels { fabricaConsultaViewModel(contenedor) }
        val clientesViewModel: ClientesViewModel by viewModels { fabricaClientesViewModel(contenedor) }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                RutaClientes(
                    consultaViewModel = consultaViewModel,
                    onNavegar = this::abrirPantalla,
                    onAtras = { abrirPantalla(Pantalla.INICIO) },
                    onCerrarSesion = this::cerrarSesion
                )
            }
        }
    }
}
