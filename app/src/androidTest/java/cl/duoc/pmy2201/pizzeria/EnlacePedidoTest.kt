package cl.duoc.pmy2201.pizzeria

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.ui.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Tiempo máximo de espera, en milisegundos, para que la pantalla muestre el pedido o el mensaje. */
private const val ESPERA_MILLIS: Long = 10_000L

/**
 * Pruebas del intent filter de [PedidosActivity] para enlaces `pizzeria://pedido/{id}`. Los intents llevan
 * el paquete de la app, así se resuelven solo dentro de ella y no aparece un selector si otra app atiende
 * el mismo esquema.
 */
class EnlacePedidoTest {

    @get:Rule
    val reglaCompose: ComposeTestRule = createEmptyComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun iniciarSesion() {
        iniciarSesionPersonal()
    }

    @After
    fun cerrarSesion() {
        cerrarSesionDePrueba()
    }

    /** Intent VIEW con el enlace del pedido [idPedido], limitado al paquete de la app. */
    private fun intentDeEnlace(idPedido: Int): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("pizzeria://pedido/$idPedido")).setPackage(contexto.packageName)

    /** Espera hasta que exista al menos un nodo que cumpla [condicion]. */
    private fun esperarNodo(condicion: SemanticsMatcher) {
        reglaCompose.waitUntil(timeoutMillis = ESPERA_MILLIS) {
            reglaCompose.onAllNodes(condicion).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Con minSdk 23 se usa la versión de `queryIntentActivities` que recibe un `Int`, obsoleta desde API 33. */
    @Suppress("DEPRECATION")
    @Test
    fun enlaceDePedidoSeResuelveAPedidosActivity() {
        val actividades: List<ResolveInfo> = contexto.packageManager.queryIntentActivities(intentDeEnlace(1), 0)

        assertEquals(
            listOf(PedidosActivity::class.java.name),
            actividades.map { actividad: ResolveInfo -> actividad.activityInfo.name }
        )
    }

    @Test
    fun abrirElEnlaceDeUnPedidoRegistradoLoMuestraSeleccionado() {
        val nombre: String = nombreUnico()
        val pedido: Pedido = registrarPedido(nombre)

        ActivityScenario.launch<PedidosActivity>(intentDeEnlace(pedido.idPedido)).use {
            val tarjetaSeleccionada: SemanticsMatcher = isSelected() and hasAnyChild(hasText(nombre))
            esperarNodo(tarjetaSeleccionada)

            reglaCompose.onNode(tarjetaSeleccionada).assertIsDisplayed()
        }
    }

    @Test
    fun abrirElEnlaceDeUnPedidoInexistenteMuestraPedidoNoEncontrado() {
        val mensaje: String = contexto.getString(R.string.mensaje_pedido_no_encontrado)

        ActivityScenario.launch<PedidosActivity>(intentDeEnlace(999_999)).use {
            esperarNodo(hasText(mensaje))

            reglaCompose.onNodeWithText(mensaje).assertIsDisplayed()
        }
    }
}
