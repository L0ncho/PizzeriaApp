package cl.duoc.pmy2201.pizzeria.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/**
 * Pantalla de inicio: el resumen del día y, debajo, los avisos de carga.
 * No tiene barra superior propia; la pone [PantallaPrincipal].
 */
@Composable
fun PantallaInicio(
    cargando: Boolean,
    resumen: ResumenDia,
    erroresCarga: List<String>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ResumenDiaCard(resumen = resumen, cargando = cargando) }
        item { AvisosCarga(errores = erroresCarga) }
    }
}

/** Vista previa de [PantallaInicio] con el resumen en 0 y sin avisos. */
@Preview(showBackground = true)
@Composable
fun PantallaInicioPreview() {
    PizzeriaAppTheme {
        PantallaInicio(
            cargando = false,
            resumen = ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null),
            erroresCarga = emptyList()
        )
    }
}
