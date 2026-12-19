package cl.duoc.pmy2201.pizzeria

/** Tiempos de las notificaciones automáticas, reunidos en un solo lugar. */
object TiemposNotificaciones {

    /**
     * Tiempo, en milisegundos, desde que el pedido sale a reparto hasta el aviso "llega en unos minutos".
     * Debe ser menor que [EntregaService.DURACION_REPARTO_MILLIS].
     */
    const val AVISO_PROXIMO_A_ENTREGAR_MILLIS: Long = 20_000L

    /** Cada cuánto, en milisegundos, [RecordatorioPedidos] revisa los pedidos pendientes. */
    const val INTERVALO_RECORDATORIO_MILLIS: Long = 15_000L

    /** Minutos que un pedido puede seguir en Recepcionado antes de recordarlo al personal. */
    const val MINUTOS_ESPERA_PREPARACION: Int = 1
}
