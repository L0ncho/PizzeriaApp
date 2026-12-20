package cl.duoc.pmy2201.pizzeria.model

import java.time.LocalDate

/** Descuento por cantidad, aplicado sobre todo el subtotal. */
const val PORCENTAJE_DESCUENTO: Double = 0.10

/** El descuento por cantidad se aplica con más de este número de pizzas en el pedido. */
const val UMBRAL_PIZZAS_DESCUENTO: Int = 3

/** IVA incluido en los precios. */
const val TASA_IVA: Double = 0.19

/** Porcentaje de la promoción especial, aplicado solo sobre el subtotal de los productos [Promocionable]. */
const val PORCENTAJE_PROMOCION: Double = 0.15

/** Fechas, ambas incluidas, en que rige la promoción especial. */
val PERIODO_PROMOCION: ClosedRange<LocalDate> = LocalDate.of(2026, 11, 3)..LocalDate.of(2026, 11, 17)

/**
 * Totales de un pedido, en pesos y con IVA incluido salvo [neto].
 *
 * @property subtotal Suma de las líneas antes de los descuentos.
 * @property descuentoCantidad Descuento por llevar más de [UMBRAL_PIZZAS_DESCUENTO] pizzas.
 * @property descuentoPromocion Descuento de la promoción especial.
 * @property total Monto a pagar.
 * @property neto Total sin IVA.
 * @property iva IVA contenido en el total.
 */
data class TotalesPedido(
    val subtotal: Double,
    val descuentoCantidad: Double,
    val descuentoPromocion: Double,
    val total: Double,
    val neto: Double,
    val iva: Double
)

/** Indica si [fecha] está dentro de [PERIODO_PROMOCION]. */
fun estaEnPeriodoPromocion(fecha: LocalDate): Boolean = fecha in PERIODO_PROMOCION

/**
 * Calcula los totales de [items] y desglosa el IVA del total. Los dos descuentos se suman, ambos calculados
 * sobre subtotales sin descontar:
 * - [PORCENTAJE_DESCUENTO] sobre todo el subtotal, con más de [UMBRAL_PIZZAS_DESCUENTO] pizzas en total.
 * - [PORCENTAJE_PROMOCION] sobre el subtotal de los items promocionables, si [fecha] está en [PERIODO_PROMOCION].
 *
 * @param fecha Fecha del pedido; se recibe como parámetro para no depender del día actual.
 */
fun calcularTotales(items: List<ItemPedido>, fecha: LocalDate): TotalesPedido {
    val subtotal: Double = items.sumOf { item: ItemPedido -> item.subtotal() }
    val cantidadPizzas: Int = items.sumOf { item: ItemPedido -> item.cantidad }
    val subtotalPromocionable: Double = items
        .filter { item: ItemPedido -> esPromocionable(item.producto) }
        .sumOf { item: ItemPedido -> item.subtotal() }
    val descuentoCantidad: Double = if (cantidadPizzas > UMBRAL_PIZZAS_DESCUENTO) subtotal * PORCENTAJE_DESCUENTO else 0.0
    val descuentoPromocion: Double =
        if (estaEnPeriodoPromocion(fecha)) subtotalPromocionable * PORCENTAJE_PROMOCION else 0.0
    val total: Double = subtotal - descuentoCantidad - descuentoPromocion
    val neto: Double = total / (1 + TASA_IVA)
    val iva: Double = total - neto
    return TotalesPedido(
        subtotal = subtotal,
        descuentoCantidad = descuentoCantidad,
        descuentoPromocion = descuentoPromocion,
        total = total,
        neto = neto,
        iva = iva
    )
}
