package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cuenta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [SesionRepository] que guarda la sesión en memoria; al cerrar la app hay que volver a iniciarla.
 */
class SesionRepositoryEnMemoria : SesionRepository {

    private val _sesion: MutableStateFlow<Cuenta?> = MutableStateFlow(null)

    override val sesion: StateFlow<Cuenta?> = _sesion.asStateFlow()

    override fun iniciar(cuenta: Cuenta) {
        _sesion.value = cuenta
    }

    override fun cerrar() {
        _sesion.value = null
    }
}
