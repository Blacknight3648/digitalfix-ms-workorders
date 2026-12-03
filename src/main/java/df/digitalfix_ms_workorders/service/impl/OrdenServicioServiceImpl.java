package df.digitalfix_ms_workorders.service.impl;

import df.digitalfix_ms_workorders.dto.CambioEstadoRequest;
import df.digitalfix_ms_workorders.dto.PaginaResponse;
import df.digitalfix_ms_workorders.dto.OrdenServicio.ActualizarOrdenServicioRequest;
import df.digitalfix_ms_workorders.dto.OrdenServicio.DetalleOrdenServicioRequest;
import df.digitalfix_ms_workorders.dto.OrdenServicio.OrdenServicioRequest;
import df.digitalfix_ms_workorders.dto.OrdenServicio.OrdenServicioResponse;
import df.digitalfix_ms_workorders.dto.Tecnico.AsignarTecnicoRequest;
import df.digitalfix_ms_workorders.enums.EstadoOrden;
import df.digitalfix_ms_workorders.model.clientes.Cliente;
import df.digitalfix_ms_workorders.model.common.DatoInvalidoException;
import df.digitalfix_ms_workorders.model.common.OperacionNoPermitidaException;
import df.digitalfix_ms_workorders.model.ordenServicio.DetalleOrdenServicio;
import df.digitalfix_ms_workorders.model.ordenServicio.OrdenServicio;
import df.digitalfix_ms_workorders.model.servicios.Servicio;
import df.digitalfix_ms_workorders.repository.ClienteRepository;
import df.digitalfix_ms_workorders.repository.OrdenServicioRepository;
import df.digitalfix_ms_workorders.service.OrdenServicioService;
import df.digitalfix_ms_workorders.service.ServicioService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Implementación de la gestión de Órdenes de Servicio comercial.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrdenServicioServiceImpl implements OrdenServicioService {

    private final OrdenServicioRepository ordenServicioRepository;
    private final ClienteRepository clienteRepository;
    private final ServicioService servicioService;

    @Override
    @Transactional
    public OrdenServicioResponse crear(OrdenServicioRequest request) {
        Cliente cliente = clienteRepository.findById(request.idCliente())
                .orElseThrow(() -> noEncontrado("No existe un cliente con id " + request.idCliente()));

        OrdenServicio orden = new OrdenServicio(cliente, request.observaciones());
        if (request.detalles() != null) {
            request.detalles().forEach(d -> agregarDetalleDelCatalogo(orden, d));
        }

        return guardar(orden);
    }

    @Override
    public PaginaResponse<OrdenServicioResponse> listar(EstadoOrden estado, Long idCliente, int pagina, int tamano) {
        Specification<OrdenServicio> filtro = (root, query, cb) -> cb.and(
                estado == null ? cb.conjunction() : cb.equal(root.get("estado"), estado),
                idCliente == null ? cb.conjunction() : cb.equal(root.get("cliente").get("idCliente"), idCliente));
        PageRequest solicitud = PageRequest.of(pagina, tamano, Sort.by(Sort.Direction.DESC, "idOrdenServicio"));
        return PaginaResponse.de(ordenServicioRepository.findAll(filtro, solicitud), OrdenServicioResponse::from);
    }

    @Override
    public OrdenServicioResponse buscarPorId(Long id) {
        return OrdenServicioResponse.from(obtener(id));
    }

    @Override
    @Transactional
    public OrdenServicioResponse actualizar(Long id, ActualizarOrdenServicioRequest request) {
        OrdenServicio orden = obtener(id);
        orden.actualizarObservaciones(request.observaciones());
        return guardar(orden);
    }

    @Override
    @Transactional
    public OrdenServicioResponse cambiarEstado(Long id, CambioEstadoRequest request) {
        OrdenServicio orden = obtener(id);
        orden.cambiarEstado(request.estado());
        return guardar(orden);
    }

    @Override
    @Transactional
    public OrdenServicioResponse asignarTecnico(Long id, AsignarTecnicoRequest request) {
        OrdenServicio orden = obtener(id);
        orden.asignarTecnico(request.idTecnico());
        return guardar(orden);
    }

    @Override
    @Transactional
    public OrdenServicioResponse agregarDetalle(Long id, DetalleOrdenServicioRequest request) {
        OrdenServicio orden = obtener(id);
        agregarDetalleDelCatalogo(orden, request);
        return guardar(orden);
    }

    @Override
    @Transactional
    public OrdenServicioResponse quitarDetalle(Long id, Long idDetalle) {
        OrdenServicio orden = obtener(id);
        DetalleOrdenServicio detalle = orden.getDetalles().stream()
                .filter(d -> Objects.equals(d.getIdDetalleServicio(), idDetalle))
                .findFirst()
                .orElseThrow(() -> new DatoInvalidoException("El detalle indicado no pertenece a esta orden de servicio"));
        orden.quitarDetalle(detalle);
        return guardar(orden);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        OrdenServicio orden = obtener(id);
        if (orden.getEstado() != EstadoOrden.CREADA) {
            throw new OperacionNoPermitidaException(
                    "Sólo se puede eliminar una orden de servicio en estado CREADA; en otro caso debe cancelarse o cerrarse");
        }
        ordenServicioRepository.delete(orden);
    }

    // El servicio debe existir y estar activo en el catálogo; sin precio explícito se cobra su tarifa.
    private void agregarDetalleDelCatalogo(OrdenServicio orden, DetalleOrdenServicioRequest request) {
        Servicio servicio = servicioService.obtenerActivo(request.idServicio());
        BigDecimal precio = request.precioUnitario() != null ? request.precioUnitario() : servicio.getTarifa();
        orden.agregarDetalle(servicio.getIdServicio(), request.cantidad(), precio);
    }

    private OrdenServicioResponse guardar(OrdenServicio orden) {
        return OrdenServicioResponse.from(ordenServicioRepository.saveAndFlush(orden));
    }

    private OrdenServicio obtener(Long id) {
        return ordenServicioRepository.findById(id)
                .orElseThrow(() -> noEncontrado("No existe una orden de servicio con id " + id));
    }

    private ResponseStatusException noEncontrado(String mensaje) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, mensaje);
    }
}

