package df.digitalfix_ms_workorders.messaging;

import df.digitalfix_ms_workorders.enums.EstadoOrden;
import df.digitalfix_ms_workorders.model.clientes.Cliente;
import df.digitalfix_ms_workorders.model.cuadrilla.Cuadrilla;
import df.digitalfix_ms_workorders.model.ordenTrabajo.DetalleOtServicio;
import df.digitalfix_ms_workorders.model.ordenTrabajo.OrdenTrabajo;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;

/**
 * Evento de dominio de una orden de trabajo. Se arma dentro de la transacción (con las entidades
 * cargadas) y se entrega a la mensajería (ms-admin-queues y Kafka) recién después del commit
 * (ver {@link OrdenTrabajoEventosListener}), así nunca se notifica un cambio que terminó en rollback.
 */
public record OrdenTrabajoEvento(
        Tipo tipo,
        Long idOrden,
        EstadoOrden estado,
        EstadoOrden estadoAnterior,
        Long idCliente,
        String clienteEmail,
        String clienteNombre,
        String clienteTelefono,
        String direccion,
        String observaciones,
        BigDecimal total,
        Long idCuadrilla,
        String nombreCuadrilla,
        Long idTecnicoLider,
        Set<Long> miembrosCuadrilla
) {

    public enum Tipo { CREADA, ESTADO_CAMBIADO, CUADRILLA_ASIGNADA }

    public OrdenTrabajoEvento(
            Tipo tipo,
            Long idOrden,
            EstadoOrden estado,
            EstadoOrden estadoAnterior,
            Long idCliente,
            String clienteEmail,
            String clienteNombre,
            String clienteTelefono,
            String direccion,
            String observaciones,
            BigDecimal total,
            Long idCuadrilla,
            String nombreCuadrilla,
            Long idTecnicoLider
    ) {
        this(tipo, idOrden, estado, estadoAnterior, idCliente, clienteEmail, clienteNombre, clienteTelefono,
                direccion, observaciones, total, idCuadrilla, nombreCuadrilla, idTecnicoLider, Set.of());
    }

    public OrdenTrabajoEvento(
            Tipo tipo,
            Long idOrden,
            EstadoOrden estado,
            String clienteEmail,
            String clienteNombre,
            String clienteTelefono,
            String direccion,
            String observaciones,
            BigDecimal total,
            Long idCuadrilla,
            String nombreCuadrilla,
            Long idTecnicoLider
    ) {
        this(tipo, idOrden, estado, null, null, clienteEmail, clienteNombre, clienteTelefono,
                direccion, observaciones, total, idCuadrilla, nombreCuadrilla, idTecnicoLider, Set.of());
    }

    public static OrdenTrabajoEvento de(Tipo tipo, OrdenTrabajo orden) {
        return de(tipo, orden, null);
    }

    public static OrdenTrabajoEvento de(Tipo tipo, OrdenTrabajo orden, EstadoOrden estadoAnterior) {
        Cliente cliente = orden.getCliente();
        Cuadrilla cuadrilla = orden.getCuadrilla();
        Long idTecnico = cuadrilla != null
                ? cuadrilla.getIdTecnicoLider()
                : orden.getDetallesServicio().stream()
                        .map(DetalleOtServicio::getIdTecnico)
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElse(null);
        Set<Long> miembros = cuadrilla != null ? Set.copyOf(cuadrilla.getMiembros()) : Set.of();
        return new OrdenTrabajoEvento(
                tipo,
                orden.getIdOrdenTrabajo(),
                orden.getEstado(),
                estadoAnterior,
                cliente.getIdCliente(),
                cliente.getEmail(),
                cliente.getNombreCompleto(),
                cliente.getTelefono(),
                cliente.getDireccion() != null ? cliente.getDireccion().textoCompleto() : null,
                orden.getObservaciones(),
                orden.getTotalManoObra(),
                cuadrilla != null ? cuadrilla.getIdCuadrilla() : null,
                cuadrilla != null ? cuadrilla.getNombre() : null,
                idTecnico,
                miembros
        );
    }
}
