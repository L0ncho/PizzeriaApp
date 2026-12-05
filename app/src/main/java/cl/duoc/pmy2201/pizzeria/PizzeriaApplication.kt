package cl.duoc.pmy2201.pizzeria

import android.app.Application

/**
 * Application de la app. Crea el [ContenedorDependencias] una sola vez, al iniciar el proceso,
 * con los assets de la aplicación. Como la Application vive mientras viva el proceso, el contenedor
 * sobrevive a la rotación y todas las Activities y ViewModels usan las mismas instancias.
 */
class PizzeriaApplication : Application() {

    /** Contenedor con los repositorios y servicios de la app; disponible desde [onCreate]. */
    lateinit var contenedor: ContenedorDependencias
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorDependencias(applicationContext.assets)
    }
}
