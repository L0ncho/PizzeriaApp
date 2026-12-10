package cl.duoc.pmy2201.pizzeria

import androidx.test.core.app.ApplicationProvider
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import org.junit.Assert.assertTrue

/*
 * Funciones comunes de las pruebas instrumentadas de :app. Trabajan con el [ContenedorDependencias] de
 * [PizzeriaApplication], que vive mientras viva el proceso y se comparte entre todas las pruebas.
 */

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
