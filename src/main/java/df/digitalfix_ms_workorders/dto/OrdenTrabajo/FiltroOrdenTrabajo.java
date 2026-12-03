package df.digitalfix_ms_workorders.dto.OrdenTrabajo;

import df.digitalfix_ms_workorders.enums.EstadoOrden;

import java.time.LocalDate;

/**
 * Filtros opcionales del listado de órdenes de trabajo (todos se combinan con AND).
 *
 * @param texto busca en el número de la orden, el nombre del cliente y el nombre o la descripción
 *              de sus servicios, sin distinguir mayúsculas
 * @param desde fecha de ingreso mínima (inclusive)
 * @param hasta fecha de ingreso máxima (inclusive, todo el día)
 */
public record FiltroOrdenTrabajo(
        EstadoOrden estado,
        Long idCliente,
        String texto,
        LocalDate desde,
        LocalDate hasta
) {
    /** Texto en minúsculas y sin espacios sobrantes; {@code null} si no hay nada que buscar. */
    public String textoNormalizado() {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
