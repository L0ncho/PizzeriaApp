package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoFormulario
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PasoFormulario

/**
 * Formulario de pedido: muestra el paso de [estado] ([PasoDatosCliente] o [PasoElegirPizzas]) y avisa cada evento.
 * No guarda datos ni decide errores ni pasos: eso lo hace `RegistroViewModel`. El mensaje de [ultimoResultado]
 * se muestra bajo el botón del paso visible.
 */
@Composable
fun FormularioPedido(
    estado: EstadoFormulario,
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    ultimoResultado: ResultadoSolicitud?,
    onCambiarDatoCliente: (CampoPedido, String) -> Unit,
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

    when (estado.paso) {
        PasoFormulario.DATOS_CLIENTE -> PasoDatosCliente(
            estado = estado,
            mensaje = mensaje,
            onCambiarDatoCliente = onCambiarDatoCliente,
            onPerderFoco = onPerderFoco,
            onContinuar = onContinuar,
            modifier = modifier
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
            onRegistrar = onRegistrar,
            modifier = modifier
        )
    }
}
