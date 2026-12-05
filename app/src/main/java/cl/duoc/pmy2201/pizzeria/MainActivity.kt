package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.pmy2201.pizzeria.ui.view.AppPizzeria
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ConsultaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RegistroViewModel

/**
 * Única Activity de la app. Obtiene el [ContenedorDependencias] desde [PizzeriaApplication], crea
 * [MainViewModel], [RegistroViewModel] y [ConsultaViewModel] con las mismas instancias de repositorios
 * y servicios, y muestra [AppPizzeria]. No tiene lógica propia: solo conecta los ViewModels con la interfaz
 * del módulo `:ui`.
 *
 * El contenedor vive en la Application y no en la Activity porque la Activity se recrea al rotar: si lo creara
 * ella, cada rotación armaría repositorios nuevos. En la Application se crea una sola vez, sobrevive a la rotación
 * y así los ViewModels nunca quedan con repositorios distintos.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val contenedor: ContenedorDependencias = (application as PizzeriaApplication).contenedor
        val mainViewModel: MainViewModel by viewModels {
            viewModelFactory {
                initializer {
                    MainViewModel(
                        productoRepository = contenedor.productoRepository,
                        inventarioRepository = contenedor.inventarioRepository,
                        repartidorRepository = contenedor.repartidorRepository,
                        clienteRepository = contenedor.clienteRepository,
                        pedidoRepository = contenedor.pedidoRepository,
                        registroPedidoService = contenedor.registroPedidoService
                    )
                }
            }
        }
        val registroViewModel: RegistroViewModel by viewModels {
            viewModelFactory {
                initializer {
                    RegistroViewModel(
                        productoRepository = contenedor.productoRepository,
                        inventarioRepository = contenedor.inventarioRepository,
                        inventarioService = contenedor.inventarioService,
                        registroPedidoService = contenedor.registroPedidoService
                    )
                }
            }
        }
        val consultaViewModel: ConsultaViewModel by viewModels {
            viewModelFactory {
                initializer {
                    ConsultaViewModel(
                        productoRepository = contenedor.productoRepository,
                        inventarioRepository = contenedor.inventarioRepository,
                        clienteRepository = contenedor.clienteRepository,
                        pedidoRepository = contenedor.pedidoRepository,
                        inventarioService = contenedor.inventarioService
                    )
                }
            }
        }

        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                AppPizzeria(
                    mainViewModel = mainViewModel,
                    registroViewModel = registroViewModel,
                    consultaViewModel = consultaViewModel
                )
            }
        }
    }
}
