package df.digitalfix_ms_workorders.controller;

import df.digitalfix_ms_workorders.dto.Portal.OrdenPortalRequest;
import df.digitalfix_ms_workorders.dto.Portal.SeguimientoOrdenResponse;
import df.digitalfix_ms_workorders.service.PortalExternoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint público para registrar pedidos del portal e-commerce como Órdenes de Trabajo
 * visibles en el panel de empleados en estado CREADA.
 */
@RestController
@RequestMapping("/api/v1/public/ordenes-trabajo")
@RequiredArgsConstructor
@Tag(name = "Portal Público (OT)", description = "Creación de órdenes desde el portal de clientes")
public class PublicPortalOrdenController {

    private final PortalExternoService portalExternoService;

    @PostMapping
    @Operation(summary = "Registrar pedido del portal como Orden de Trabajo")
    public ResponseEntity<SeguimientoOrdenResponse> crearDesdePortal(@Valid @RequestBody OrdenPortalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(portalExternoService.crearOrden(request));
    }
}

