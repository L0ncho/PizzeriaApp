package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla

/**
 * Opción del menú de la barra superior que lleva a [pantalla].
 *
 * @property titulo Recurso del título de la sección, usado en el menú, la barra superior y los accesos directos.
 * @property icono Ícono que acompaña al título en el menú y en los accesos directos.
 */
data class OpcionMenu(
    val pantalla: Pantalla,
    @StringRes val titulo: Int,
    val icono: ImageVector
)

/**
 * Opciones del menú, una por cada [Pantalla] y en el orden del enum. Es la única fuente de títulos e íconos
 * del menú, la barra superior y los accesos directos de Inicio.
 */
val opcionesMenu: List<OpcionMenu> = listOf(
    OpcionMenu(pantalla = Pantalla.INICIO, titulo = R.string.seccion_inicio, icono = Icons.Default.Home),
    OpcionMenu(pantalla = Pantalla.NUEVO_PEDIDO, titulo = R.string.seccion_nuevo_pedido, icono = Icons.Default.Add),
    OpcionMenu(pantalla = Pantalla.PEDIDOS, titulo = R.string.seccion_pedidos, icono = Icons.AutoMirrored.Filled.List),
    OpcionMenu(pantalla = Pantalla.CLIENTES, titulo = R.string.seccion_clientes, icono = Icons.Default.Person),
    OpcionMenu(pantalla = Pantalla.REPARTIDORES, titulo = R.string.seccion_repartidores, icono = Icons.Default.LocationOn),
    OpcionMenu(pantalla = Pantalla.PRODUCTOS, titulo = R.string.seccion_productos, icono = Icons.Default.ShoppingCart)
)

/** Retorna las [opcionesMenu] que van como accesos directos en [PantallaInicio]: todas menos la de Inicio. */
fun accesosDirectos(): List<OpcionMenu> =
    opcionesMenu.filter { opcion: OpcionMenu -> opcion.pantalla != Pantalla.INICIO }

/** Retorna el recurso del título de la sección de [pantalla], tomado de [opcionesMenu]. */
@StringRes
fun tituloDe(pantalla: Pantalla): Int =
    opcionesMenu.first { opcion: OpcionMenu -> opcion.pantalla == pantalla }.titulo
