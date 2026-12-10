package cl.duoc.pmy2201.pizzeria

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application de la app. Crea el [ContenedorDependencias] una sola vez, al iniciar el proceso,
 * con los assets de la aplicación. Como la Application vive mientras viva el proceso, el contenedor
 * sobrevive a la rotación y todas las Activities y ViewModels usan las mismas instancias.
 *
 * Después de crear el contenedor lanza en segundo plano la carga de productos, inventario y repartidores.
 * Así los datos existen aunque Android abra la app directamente en una Activity distinta de Inicio
 * (por ejemplo, al restaurar la sección que estaba al frente), donde [cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel]
 * no se crea. Cuando sí se abre Inicio, el ViewModel también llama a `cargar()` para mostrar sus etapas;
 * no hay doble lectura porque `cargar()` es `@Synchronized` y no vuelve a leer los archivos si ya se cargaron.
 */
class PizzeriaApplication : Application() {

    /**
     * Scope de las tareas de fondo de la Application; vive tanto como el proceso. Usa [SupervisorJob] para que
     * una tarea que falle no cancele las demás, y [Dispatchers.IO] porque la carga lee archivos.
     */
    private val alcanceAplicacion: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Contenedor con los repositorios y servicios de la app; disponible desde [onCreate]. */
    lateinit var contenedor: ContenedorDependencias
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorDependencias(applicationContext.assets)
        alcanceAplicacion.launch {
            contenedor.productoRepository.cargar()
            contenedor.inventarioRepository.cargar()
            contenedor.repartidorRepository.cargar()
        }
    }
}
