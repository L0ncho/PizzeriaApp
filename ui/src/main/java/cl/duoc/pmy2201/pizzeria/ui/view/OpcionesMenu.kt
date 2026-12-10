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
 * @property pantalla Pantalla a la que se navega al elegir la opción.
 * @property titulo Recurso del título de la sección, usado en el menú y en la barra superior.
 * @property icono Ícono que acompaña al título en el menú.
 */
data class OpcionMenu(
    val pantalla: Pantalla,
    @StringRes val titulo: Int,
    val icono: ImageVector
)

/**
 * Opciones del menú, una por cada [Pantalla] y en el orden del enum.
 * Se definen en un solo lugar para que la barra superior y el menú no repitan textos ni íconos.
 */
val opcionesMenu: List<OpcionMenu> = listOf(
    OpcionMenu(pantalla = Pantalla.INICIO, titulo = R.string.seccion_inicio, icono = Icons.Default.Home),
    OpcionMenu(pantalla = Pantalla.NUEVO_PEDIDO, titulo = R.string.seccion_nuevo_pedido, icono = Icons.Default.Add),
    OpcionMenu(pantalla = Pantalla.PEDIDOS, titulo = R.string.seccion_pedidos, icono = Icons.AutoMirrored.Filled.List),
    OpcionMenu(pantalla = Pantalla.CLIENTES, titulo = R.string.seccion_clientes, icono = Icons.Default.Person),
    OpcionMenu(pantalla = Pantalla.REPARTIDORES, titulo = R.string.seccion_repartidores, icono = Icons.Default.LocationOn),
    OpcionMenu(pantalla = Pantalla.PRODUCTOS, titulo = R.string.seccion_productos, icono = Icons.Default.ShoppingCart)
)

/**
 * Retorna las [opcionesMenu] que se muestran como accesos directos en [PantallaInicio], en el mismo orden.
 * Excluye [Pantalla.INICIO] porque el operador ya está en esa pantalla.
 */
fun accesosDirectos(): List<OpcionMenu> =
    opcionesMenu.filter { opcion: OpcionMenu -> opcion.pantalla != Pantalla.INICIO }

/** Retorna el recurso del título de la sección de [pantalla], tomado de [opcionesMenu]. */
@StringRes
fun tituloDe(pantalla: Pantalla): Int =
    opcionesMenu.first { opcion: OpcionMenu -> opcion.pantalla == pantalla }.titulo
