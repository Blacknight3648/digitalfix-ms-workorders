package df.digitalfix_ms_workorders.controller;

import df.digitalfix_ms_workorders.dto.CambioEstadoRequest;
import df.digitalfix_ms_workorders.dto.OrdenTrabajo.ActualizarOrdenTrabajoRequest;
import df.digitalfix_ms_workorders.dto.Portal.OrdenPortalRequest;
import df.digitalfix_ms_workorders.dto.Portal.SeguimientoOrdenResponse;
import df.digitalfix_ms_workorders.enums.EstadoOrden;
import df.digitalfix_ms_workorders.integration.kafka.SeguimientoSseRegistry;
import df.digitalfix_ms_workorders.security.TrackingTokenService;
import df.digitalfix_ms_workorders.service.OrdenTrabajoService;
import df.digitalfix_ms_workorders.service.PortalExternoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Endpoint público para registrar pedidos del portal e-commerce como Órdenes de Trabajo
 * visibles en el panel de empleados en estado CREADA, y para seguir su estado en tiempo real.
 */
@RestController
@RequestMapping("/api/v1/public/ordenes-trabajo")
@RequiredArgsConstructor
@Tag(name = "Portal Público (OT)", description = "Creación y seguimiento en tiempo real de órdenes desde el portal de clientes")
public class PublicPortalOrdenController {

    private final PortalExternoService portalExternoService;
    private final OrdenTrabajoService ordenTrabajoService;
    private final TrackingTokenService trackingTokenService;
    private final SeguimientoSseRegistry seguimientoSseRegistry;

    @PostMapping
    @Operation(summary = "Registrar pedido del portal como Orden de Trabajo")
    public ResponseEntity<SeguimientoOrdenResponse> crearDesdePortal(@Valid @RequestBody OrdenPortalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(portalExternoService.crearOrden(request));
    }

    @GetMapping("/seguimiento/{token}")
    @Operation(summary = "Consultar seguimiento público de una OT mediante su token único")
    public ResponseEntity<SeguimientoOrdenResponse> consultarSeguimiento(@PathVariable String token) {
        Long idOrden = trackingTokenService.validarYExtraerId(token);
        return ResponseEntity.ok(portalExternoService.seguimientoPorId(idOrden));
    }

    @GetMapping(value = "/seguimiento/{token}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Stream SSE en tiempo real (Kafka) del seguimiento de una OT")
    public SseEmitter streamSeguimiento(@PathVariable String token) {
        Long idOrden = trackingTokenService.validarYExtraerId(token);
        return seguimientoSseRegistry.suscribir(idOrden);
    }

    @PutMapping("/seguimiento/{token}")
    @Operation(summary = "Editar datos de contacto o dirección desde el link de seguimiento")
    public ResponseEntity<SeguimientoOrdenResponse> actualizarDesdeSeguimiento(
            @PathVariable String token,
            @Valid @RequestBody ActualizarOrdenTrabajoRequest request) {
        Long idOrden = trackingTokenService.validarYExtraerId(token);
        ordenTrabajoService.actualizar(idOrden, request);
        return ResponseEntity.ok(portalExternoService.seguimientoPorId(idOrden));
    }

    @PostMapping("/seguimiento/{token}/cancelar")
    @Operation(summary = "Cancelar orden desde el link de seguimiento")
    public ResponseEntity<SeguimientoOrdenResponse> cancelarDesdeSeguimiento(@PathVariable String token) {
        Long idOrden = trackingTokenService.validarYExtraerId(token);
        ordenTrabajoService.cambiarEstado(idOrden, new CambioEstadoRequest(EstadoOrden.CANCELADA));
        return ResponseEntity.ok(portalExternoService.seguimientoPorId(idOrden));
    }
}

