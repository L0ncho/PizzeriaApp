package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda

/**
 * Retorna el texto con que se comparte [pedido], una línea por dato y en este orden: título con el número
 * del pedido, nombre del cliente, pizzas con su tamaño (ver [textoPizzas]), dirección de entrega, estado (ver [recursoEstado]),
 * repartidor (solo si tiene uno) y total formateado. La primera línea sirve como asunto.
 *
 * No incluye el teléfono ni el correo del cliente: el texto sale de la app hacia otras aplicaciones
 * y no debe exponer sus datos de contacto.
 *
 * Solo formatea para mostrar; recibe [contexto] para leer los textos de strings.xml.
 */
fun textoCompartirPedido(pedido: Pedido, contexto: Context): String {
    val repartidor: Repartidor? = pedido.repartidor
    val lineas: List<String> = buildList {
        add(contexto.getString(R.string.compartir_titulo, pedido.idPedido))
        add(contexto.getString(R.string.compartir_cliente, pedido.cliente.nombre))
        add(
            contexto.getString(
                R.string.compartir_pizzas,
                textoPizzas(pedido.items) { tamano: TamanoPizza -> nombreTamano(tamano, contexto) }
            )
        )
        add(contexto.getString(R.string.pedido_entrega, pedido.direccionEntrega))
        add(contexto.getString(R.string.compartir_estado, contexto.getString(recursoEstado(pedido.estado))))
        if (repartidor != null) {
            add(contexto.getString(R.string.pedido_repartidor, repartidor.id, repartidor.nombre))
        }
        add(contexto.getString(R.string.compartir_total, FormatoMoneda.formatear(pedido.calcularTotal().total)))
    }
    return lineas.joinToString("\n")
}
