package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/**
 * Pantalla del cliente con su título "Mis pedidos", una tarjeta con la promoción vigente y sus pedidos en dos
 * secciones, "En curso" y "Pedidos anteriores", cada pedido en una [TarjetaPedido] de solo lectura.
 * Sin pedidos muestra "Aún no tienes pedidos". Las secciones y el aviso aparecen y desaparecen con Fade In y
 * Fade Out de [DURACION_FADE_MILLIS]. El botón "Cerrar sesión" llama a [onCerrarSesion].
 *
 * [ContenedorCuenta] ya se desplaza en vertical, por eso los pedidos van en un `Column` y no en un `LazyColumn`.
 */
@Composable
fun PantallaMisPedidos(
    enCurso: List<Pedido>,
    anteriores: List<Pedido>,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier
) {
    ContenedorCuenta(modifier = modifier) {
        TituloCuenta(texto = R.string.titulo_mis_pedidos)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Text(
                text = stringResource(R.string.promocion_descuento),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp)
            )
        }
        AparecerConFade(visible = enCurso.isEmpty() && anteriores.isEmpty()) {
            Text(text = stringResource(R.string.mis_pedidos_vacio), style = MaterialTheme.typography.bodyMedium)
        }
        AparecerConFade(visible = enCurso.isNotEmpty()) {
            SeccionMisPedidos(titulo = R.string.filtro_en_curso, pedidos = enCurso)
        }
        AparecerConFade(visible = anteriores.isNotEmpty()) {
            SeccionMisPedidos(titulo = R.string.mis_pedidos_anteriores, pedidos = anteriores)
        }
        OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.opcion_cerrar_sesion))
        }
    }
}

/** Muestra [contenido] mientras [visible] sea true, con Fade In y Fade Out de [DURACION_FADE_MILLIS]. */
@Composable
private fun AparecerConFade(visible: Boolean, contenido: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS)),
        exit = fadeOut(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS))
    ) {
        contenido()
    }
}

/**
 * Sección con su [titulo] y una [TarjetaPedido] de solo lectura por pedido. Cada tarjeta va con la clave de su
 * pedido, así el historial abierto sigue a su pedido cuando la lista cambia.
 */
@Composable
private fun SeccionMisPedidos(@StringRes titulo: Int, pedidos: List<Pedido>) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(titulo), style = MaterialTheme.typography.titleSmall)
        pedidos.forEach { pedido: Pedido ->
            key(pedido.idPedido) {
                TarjetaPedido(
                    pedido = pedido,
                    hayRepartidorDisponible = false,
                    destacada = false,
                    onAvanzar = { _: Int -> },
                    onSolicitarCancelar = { _: Int -> },
                    onPedirEliminar = { _: Int -> },
                    onCompartir = { _: Pedido -> },
                    soloLectura = true
                )
            }
        }
    }
}

/** Vista previa de [PantallaMisPedidos] sin pedidos. */
@Preview(showBackground = true)
@Composable
fun PantallaMisPedidosPreview() {
    PizzeriaAppTheme {
        PantallaMisPedidos(enCurso = emptyList(), anteriores = emptyList(), onCerrarSesion = {})
    }
}
