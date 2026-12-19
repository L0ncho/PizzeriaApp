package cl.duoc.pmy2201.pizzeria

import android.Manifest
import android.app.Instrumentation
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.service.notification.StatusBarNotification
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.Rol
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import org.junit.Assert.assertTrue

/*
 * Funciones comunes de las pruebas instrumentadas de :app. Trabajan con el [ContenedorDependencias] de
 * [PizzeriaApplication], que vive mientras viva el proceso y se comparte entre todas las pruebas.
 */

/** Intervalo, en milisegundos, entre cada revisión de una condición que se espera con [esperarHasta]. */
private const val INTERVALO_MILLIS: Long = 250L

/**
 * Revisa [condicion] cada [INTERVALO_MILLIS] hasta que se cumpla o pasen [timeoutMillis]; retorna si se cumplió.
 * Sirve para esperar cambios que ocurren en otro hilo o en el sistema (un servicio, un cambio de red) sin
 * depender de una espera fija.
 */
fun esperarHasta(timeoutMillis: Long, condicion: () -> Boolean): Boolean {
    val limite: Long = System.currentTimeMillis() + timeoutMillis
    while (System.currentTimeMillis() < limite) {
        if (condicion()) return true
        Thread.sleep(INTERVALO_MILLIS)
    }
    return condicion()
}

/**
 * En API 33+ concede a la app el permiso de notificaciones, para que el diálogo con que el login lo pide no tape
 * la pantalla durante las pruebas y para que [EntregaService] publique sus notificaciones.
 * En versiones anteriores no es un permiso que se pida, así que no hace nada.
 */
fun concederNotificaciones() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val instrumentacion: Instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentacion.uiAutomation.grantRuntimePermission(
            instrumentacion.targetContext.packageName,
            Manifest.permission.POST_NOTIFICATIONS
        )
    }
}

/** Cuenta las notificaciones activas de la app cuyo texto es [texto]. */
fun contarNotificacionesConTexto(texto: String): Int {
    val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext
    val notificaciones: Array<StatusBarNotification> =
        contexto.getSystemService(NotificationManager::class.java).activeNotifications
    return notificaciones.count { activa: StatusBarNotification ->
        activa.notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() == texto
    }
}

/** Indica si la app tiene una notificación activa con el texto [texto]. */
fun hayNotificacionConTexto(texto: String): Boolean = contarNotificacionesConTexto(texto) > 0

/** Retorna el contenedor de la Application, que comparten todas las pruebas del proceso. */
private fun contenedorDeLaApp(): ContenedorDependencias =
    ApplicationProvider.getApplicationContext<PizzeriaApplication>().contenedor

/** Inicia la sesión de una cuenta de prueba con [rol] directo en el repositorio de sesión, sin guardar la cuenta. */
private fun iniciarSesionDePrueba(rol: Rol) {
    contenedorDeLaApp().sesionRepository.iniciar(
        Cuenta(correo = "sesion.prueba@example.com", rol = rol, sal = "", hash = "")
    )
}

/** Inicia una sesión del personal, necesaria para abrir sus Activities. */
fun iniciarSesionPersonal() {
    iniciarSesionDePrueba(Rol.PERSONAL)
}

/** Inicia una sesión de cliente, necesaria para abrir [ClienteActivity]. */
fun iniciarSesionCliente() {
    iniciarSesionDePrueba(Rol.CLIENTE)
}

/** Cierra la sesión iniciada en la prueba, para que no pase a las siguientes. */
fun cerrarSesionDePrueba() {
    contenedorDeLaApp().sesionRepository.cerrar()
}

/**
 * Retorna un nombre de cliente que no se repite entre pruebas, para distinguir sus datos en el contenedor
 * compartido. El nombre solo admite letras, así que los dígitos de [System.nanoTime] se convierten en letras
 * de la "a" a la "j".
 */
fun nombreUnico(): String =
    "Cliente " + System.nanoTime().toString().map { digito: Char -> 'a' + (digito - '0') }.joinToString("")

/**
 * Registra con el contenedor de la Application un pedido de una Pepperoni para [nombre] y lo retorna.
 * Antes carga los CSV; si la Application ya los cargó, `cargar()` no vuelve a leerlos. Falla la prueba
 * si el pedido no queda registrado.
 */
fun registrarPedido(nombre: String): Pedido {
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
