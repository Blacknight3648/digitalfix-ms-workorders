package df.digitalfix_ms_workorders.service;

import df.digitalfix_ms_workorders.dto.CambioEstadoRequest;
import df.digitalfix_ms_workorders.dto.PaginaResponse;
import df.digitalfix_ms_workorders.dto.Cuadrilla.AsignarCuadrillaRequest;
import df.digitalfix_ms_workorders.dto.OrdenServicio.DetalleServicioRequest;
import df.digitalfix_ms_workorders.dto.OrdenTrabajo.ActualizarOrdenTrabajoRequest;
import df.digitalfix_ms_workorders.dto.OrdenTrabajo.FiltroOrdenTrabajo;
import df.digitalfix_ms_workorders.dto.OrdenTrabajo.OrdenTrabajoRequest;
import df.digitalfix_ms_workorders.dto.OrdenTrabajo.OrdenTrabajoResponse;
import df.digitalfix_ms_workorders.dto.Repuesto.DetalleRepuestoRequest;
import df.digitalfix_ms_workorders.dto.Tecnico.AsignarTecnicoRequest;
import df.digitalfix_ms_workorders.enums.EstadoOrden;

import java.util.List;
import java.util.Map;

/**
 * Contrato de servicio para la orquestacion y gestion del ciclo de vida de Ordenes de Trabajo (OT).
 */
public interface OrdenTrabajoService {

    OrdenTrabajoResponse crear(OrdenTrabajoRequest request);

    /** Página {@code pagina} (desde 0) de las órdenes que cumplen el filtro, las más recientes primero. */
    PaginaResponse<OrdenTrabajoResponse> listar(FiltroOrdenTrabajo filtro, int pagina, int tamano);

    /** Todas las órdenes de un cliente, las más recientes primero (portal de clientes). */
    List<OrdenTrabajoResponse> listarDelCliente(Long idCliente);

    /** Cantidad de órdenes en cada estado (todos los estados, con 0 si no hay ninguna). */
    Map<EstadoOrden, Long> contarPorEstado();

    OrdenTrabajoResponse buscarPorId(Long id);

    OrdenTrabajoResponse actualizar(Long id, ActualizarOrdenTrabajoRequest request);

    OrdenTrabajoResponse cambiarEstado(Long id, CambioEstadoRequest request);

    OrdenTrabajoResponse agregarServicio(Long id, DetalleServicioRequest request);

    OrdenTrabajoResponse asignarTecnico(Long id, Long idDetalleServicio, AsignarTecnicoRequest request);

    OrdenTrabajoResponse asignarCuadrilla(Long id, AsignarCuadrillaRequest request);

    OrdenTrabajoResponse quitarServicio(Long id, Long idDetalleServicio);

    OrdenTrabajoResponse agregarRepuesto(Long id, DetalleRepuestoRequest request);

    OrdenTrabajoResponse quitarRepuesto(Long id, Long idDetalleRepuesto);

    void eliminar(Long id);

    OrdenTrabajoResponse reenviarConfirmacion(Long id, String emailDestino);

    OrdenTrabajoResponse tomarTrabajo(Long id, Long idTecnico);
}