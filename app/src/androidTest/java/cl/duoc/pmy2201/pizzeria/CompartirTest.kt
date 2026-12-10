package cl.duoc.pmy2201.pizzeria

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import cl.duoc.pmy2201.pizzeria.ui.R
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Rule

/** Tiempo máximo de espera, en milisegundos, para que el pedido aparezca en Pedidos. */
private const val ESPERA_MILLIS: Long = 10_000L

/**
 * Prueba de [compartirTexto] desde la Activity real de Pedidos.
 *
 * El pedido se registra directo con el [ContenedorDependencias] de [PizzeriaApplication], que se comparte con
 * las demás pruebas del proceso, por eso el cliente lleva un nombre único. Espresso-Intents responde a todo
 * intent con un resultado vacío, así el selector del sistema no se abre y la prueba solo revisa el intent enviado.
 */
class CompartirTest {

    @get:Rule
    val reglaCompose: ComposeTestRule = createEmptyComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private lateinit var escenario: ActivityScenario<PedidosActivity>

    @After
    fun cerrar() {
        Intents.release()
        escenario.close()
    }

    /**
     * Retorna un nombre de cliente que no se repite entre pruebas. El nombre solo admite letras,
     * así que los dígitos de [System.nanoTime] se convierten en letras de la "a" a la "j".
     */
    private fun nombreUnico(): String =
        "Cliente " + System.nanoTime().toString().map { digito: Char -> 'a' + (digito - '0') }.joinToString("")

    /**
     * Registra con el contenedor de la Application un pedido de una Pepperoni para [nombre] y lo retorna.
     * Antes carga los CSV; si la Application ya los cargó, `cargar()` no vuelve a leerlos.
     */
    private fun registrarPedido(nombre: String): Pedido {
        val contenedor: ContenedorDependencias =
            ApplicationProvider.getApplicationContext<PizzeriaApplication>().contenedor
        contenedor.productoRepository.cargar()
        contenedor.inventarioRepository.cargar()
        contenedor.repartidorRepository.cargar()
        val pepperoni: Producto = contenedor.productoRepository.productos.value
            .first { producto: Producto -> producto.nombre == "Pepperoni" }

        val resultado: ResultadoSolicitud = contenedor.registroPedidoService.registrar(
            SolicitudPedido(
                nombre = nombre,
                telefono = "912345678",
                correo = "",
                direccion = "Avenida Siempre Viva 742",
                cantidades = mapOf(pepperoni to 1),
                notas = ""
            )
        )
        assertTrue(resultado is ResultadoSolicitud.Registrado)
        return (resultado as ResultadoSolicitud.Registrado).pedido
    }

    @Test
    fun tocarCompartirEnPedidosEnviaElSelectorConElTextoDelPedido() {
        val nombre: String = nombreUnico()
        val pedido: Pedido = registrarPedido(nombre)
        val asunto: String = contexto.getString(R.string.compartir_titulo, pedido.idPedido)

        escenario = ActivityScenario.launch(PedidosActivity::class.java)
        Intents.init()
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))

        // El botón Compartir y el nombre del cliente son hermanos dentro de la tarjeta del pedido.
        val compartirDelPedido: SemanticsMatcher =
            hasText(contexto.getString(R.string.boton_compartir)) and hasAnySibling(hasText(nombre))
        reglaCompose.waitUntil(timeoutMillis = ESPERA_MILLIS) {
            reglaCompose.onAllNodes(compartirDelPedido).fetchSemanticsNodes().isNotEmpty()
        }
        reglaCompose.onNode(compartirDelPedido).performScrollTo().performClick()

        intended(
            allOf(
                hasAction(Intent.ACTION_CHOOSER),
                hasExtra(
                    Intent.EXTRA_INTENT,
                    allOf(
                        hasAction(Intent.ACTION_SEND),
                        hasType("text/plain"),
                        hasExtra(Intent.EXTRA_TEXT, containsString(nombre)),
                        hasExtra(Intent.EXTRA_SUBJECT, asunto)
                    )
                )
            )
        )
    }
}
