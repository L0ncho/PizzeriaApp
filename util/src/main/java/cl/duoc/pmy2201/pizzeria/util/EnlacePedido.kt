package cl.duoc.pmy2201.pizzeria.util

import java.net.URI
import java.net.URISyntaxException

/**
 * Retorna el id de pedido de un enlace `pizzeria://pedido/{id}`; por ejemplo, `"pizzeria://pedido/7"` → `7`.
 * El id debe ser el único segmento de la ruta y un entero mayor que 0. Retorna null si [enlace] es null o no
 * tiene esa forma. Usa [URI] porque `:util` no depende de Android.
 */
fun idPedidoDesdeEnlace(enlace: String?): Int? {
    if (enlace == null) return null
    val uri: URI = try {
        URI(enlace)
    } catch (excepcion: URISyntaxException) {
        return null
    }
    if (uri.scheme != "pizzeria" || uri.host != "pedido") return null
    val segmentos: List<String> = uri.path.orEmpty().removePrefix("/").split("/")
    val id: Int? = if (segmentos.size == 1) segmentos.single().toIntOrNull() else null
    return id?.takeIf { valor: Int -> valor > 0 }
}
