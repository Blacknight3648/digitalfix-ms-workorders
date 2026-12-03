package df.digitalfix_ms_workorders.controller;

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
import df.digitalfix_ms_workorders.service.OrdenTrabajoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/ordenes-trabajo")
@RequiredArgsConstructor
@Tag(name = "Órdenes de Trabajo", description = "Gestión del ciclo de vida técnico de cuadrillas en terreno, asignación de mano de obra y consumo de repuestos")
public class OrdenTrabajoController {

    static final long TAMANO_MAXIMO = 100;

    private final OrdenTrabajoService service;

    @PostMapping
    @Operation(summary = "Crear orden de trabajo", description = "Crea una nueva orden de trabajo en terreno asociada a un cliente. Inicia en estado CREADA.")
    public ResponseEntity<OrdenTrabajoResponse> crear(@Valid @RequestBody OrdenTrabajoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(request));
    }

    @GetMapping
    @Operation(summary = "Listar órdenes de trabajo (paginado)",
            description = "Una página de órdenes de trabajo, las más recientes primero. Filtros opcionales: estado, cliente, "
                    + "texto (número de orden, cliente o servicio) y rango de fechas de ingreso. 'pagina' parte en 0.")
    public ResponseEntity<PaginaResponse<OrdenTrabajoResponse>> listar(
            @RequestParam(required = false) EstadoOrden estado,
            @RequestParam(required = false) Long idCliente,
            @RequestParam(required = false) @Size(max = 100) String texto,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "0") @PositiveOrZero int pagina,
            @RequestParam(defaultValue = "10") @Min(1) @Max(TAMANO_MAXIMO) int tamano) {
        FiltroOrdenTrabajo filtro = new FiltroOrdenTrabajo(estado, idCliente, texto, desde, hasta);
        return ResponseEntity.ok(service.listar(filtro, pagina, tamano));
    }

    @GetMapping("/conteo-por-estado")
    @Operation(summary = "Cantidad de órdenes por estado", description = "Totales de todas las órdenes de trabajo en cada estado, para los filtros rápidos.")
    public ResponseEntity<Map<EstadoOrden, Long>> contarPorEstado() {
        return ResponseEntity.ok(service.contarPorEstado());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar orden de trabajo por ID", description = "Retorna el detalle completo de la OT con sus servicios, técnicos asignados y repuestos vinculados a proveedores.")
    public ResponseEntity<OrdenTrabajoResponse> buscarPorId(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar observaciones", description = "Modifica las observaciones de la orden de trabajo si no está en estado terminal.")
    public ResponseEntity<OrdenTrabajoResponse> actualizar(
            @PathVariable @Positive Long id, @Valid @RequestBody ActualizarOrdenTrabajoRequest request) {
        return ResponseEntity.ok(service.actualizar(id, request));
    }

    @PutMapping("/{id}/estado")
    @Operation(summary = "Cambiar estado de la orden de trabajo", description = "Avanza el estado de la orden (CREADA -> ASIGNADA -> EN_DESPLAZAMIENTO -> EN_EJECUCION -> CERRADA / CANCELADA). Requiere que exista al menos un técnico asignado en los servicios para poder avanzar a ASIGNADA.")
    public ResponseEntity<OrdenTrabajoResponse> cambiarEstado(
            @PathVariable @Positive Long id, @Valid @RequestBody CambioEstadoRequest request) {
        return ResponseEntity.ok(service.cambiarEstado(id, request));
    }

    @PostMapping("/{id}/servicios")
    @Operation(summary = "Agregar servicio a la orden de trabajo", description = "Registra una labor técnica con técnico asignado, descripción y precio de mano de obra.")
    public ResponseEntity<OrdenTrabajoResponse> agregarServicio(
            @PathVariable @Positive Long id, @Valid @RequestBody DetalleServicioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.agregarServicio(id, request));
    }

    @PutMapping("/{id}/servicios/{idDetalle}/tecnico")
    @Operation(summary = "Asignar técnico a un servicio", description = "Asigna o reasigna un técnico especialista al servicio técnico de la orden de trabajo.")
    public ResponseEntity<OrdenTrabajoResponse> asignarTecnico(
            @PathVariable @Positive Long id, @PathVariable @Positive Long idDetalle,
            @Valid @RequestBody AsignarTecnicoRequest request) {
        return ResponseEntity.ok(service.asignarTecnico(id, idDetalle, request));
    }

    @PutMapping("/{id}/cuadrilla")
    @Operation(summary = "Asignar cuadrilla de terreno a la orden de trabajo",
            description = "Coordina el despacho de una cuadrilla con bloqueo pesimista (ACID) y avanza el estado a ASIGNADA.")
    public ResponseEntity<OrdenTrabajoResponse> asignarCuadrilla(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AsignarCuadrillaRequest request) {
        return ResponseEntity.ok(service.asignarCuadrilla(id, request));
    }

    @DeleteMapping("/{id}/servicios/{idDetalle}")
    @Operation(summary = "Quitar servicio", description = "Elimina un servicio técnico de una orden de trabajo editable.")
    public ResponseEntity<OrdenTrabajoResponse> quitarServicio(
            @PathVariable @Positive Long id, @PathVariable @Positive Long idDetalle) {
        return ResponseEntity.ok(service.quitarServicio(id, idDetalle));
    }

    @PostMapping("/{id}/repuestos")
    @Operation(summary = "Agregar repuesto de proveedor", description = "Registra repuestos utilizados en terreno vinculados a un proveedor específico.")
    public ResponseEntity<OrdenTrabajoResponse> agregarRepuesto(
            @PathVariable @Positive Long id, @Valid @RequestBody DetalleRepuestoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.agregarRepuesto(id, request));
    }

    @DeleteMapping("/{id}/repuestos/{idDetalle}")
    @Operation(summary = "Quitar repuesto", description = "Remueve un repuesto registrado de una orden de trabajo editable.")
    public ResponseEntity<OrdenTrabajoResponse> quitarRepuesto(
            @PathVariable @Positive Long id, @PathVariable @Positive Long idDetalle) {
        return ResponseEntity.ok(service.quitarRepuesto(id, idDetalle));
    }

    @PostMapping("/{id}/tomar")
    @Operation(summary = "Tomar orden de trabajo disponible", description = "Permite a un técnico tomar una orden CREADA asignándola a su cuadrilla disponible o a sí mismo.")
    public ResponseEntity<OrdenTrabajoResponse> tomarTrabajo(
            @PathVariable @Positive Long id,
            @RequestBody(required = false) Map<String, Long> body,
            @AuthenticationPrincipal Jwt jwt) {
        Long idTecnico = body != null ? body.get("idTecnico") : null;
        if (idTecnico == null && jwt != null) {
            Object claim = jwt.getClaim("userId");
            if (claim instanceof Number n) {
                idTecnico = n.longValue();
            }
        }
        return ResponseEntity.ok(service.tomarTrabajo(id, idTecnico));
    }

    @PostMapping("/{id}/reenviar-confirmacion")
    @Operation(summary = "Reenviar correo de confirmación de orden", description = "Opcionalmente actualiza el correo del cliente y reenvía la confirmación con el link de seguimiento.")
    public ResponseEntity<OrdenTrabajoResponse> reenviarConfirmacion(
            @PathVariable @Positive Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String email = body != null ? body.get("email") : null;
        return ResponseEntity.ok(service.reenviarConfirmacion(id, email));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar orden de trabajo", description = "Elimina una orden de trabajo únicamente si está en estado inicial CREADA.")
    public ResponseEntity<Void> eliminar(@PathVariable @Positive Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
