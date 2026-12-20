package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoFormulario
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PasoFormulario

/**
 * Formulario de pedido: muestra el paso de [estado] ([PasoDatosCliente] o [PasoElegirPizzas]), con un fundido
 * al cambiar, y avisa cada evento. No guarda datos ni decide errores ni pasos: eso lo hace `RegistroViewModel`.
 * El mensaje de [ultimoResultado] va bajo el botón del paso visible, y los clientes de [sugerencias] bajo el nombre.
 */
@Composable
fun FormularioPedido(
    estado: EstadoFormulario,
    sugerencias: List<Cliente>,
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    ultimoResultado: ResultadoSolicitud?,
    onCambiarDatoCliente: (CampoPedido, String) -> Unit,
    onElegirCliente: (Cliente) -> Unit,
    onPerderFoco: (CampoPedido) -> Unit,
    onContinuar: () -> Unit,
    onVolver: () -> Unit,
    onCambiarCantidad: (Producto, Int) -> Unit,
    onCambiarTamano: (TamanoPizza) -> Unit,
    onCambiarNotas: (String) -> Unit,
    onRegistrar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mensaje: MensajeOperador? = ultimoResultado?.let { resultado: ResultadoSolicitud -> mensajeResultado(resultado) }

    Crossfade(
        targetState = estado.paso,
        modifier = modifier,
        animationSpec = tween(durationMillis = DURACION_FADE_MILLIS),
        label = "pasoFormularioPedido"
    ) { paso: PasoFormulario ->
        when (paso) {
            PasoFormulario.DATOS_CLIENTE -> PasoDatosCliente(
                estado = estado,
                sugerencias = sugerencias,
                mensaje = mensaje,
                onCambiarDatoCliente = onCambiarDatoCliente,
                onElegirCliente = onElegirCliente,
                onPerderFoco = onPerderFoco,
                onContinuar = onContinuar
            )
            PasoFormulario.ELEGIR_PIZZAS -> PasoElegirPizzas(
                estado = estado,
                productos = productos,
                disponibilidad = disponibilidad,
                mensaje = mensaje,
                onVolver = onVolver,
                onCambiarCantidad = onCambiarCantidad,
                onCambiarTamano = onCambiarTamano,
                onCambiarNotas = onCambiarNotas,
                onRegistrar = onRegistrar
            )
        }
    }
}
