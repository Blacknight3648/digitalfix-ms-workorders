package df.digitalfix_ms_workorders.repository;

import df.digitalfix_ms_workorders.dto.OrdenTrabajo.FiltroOrdenTrabajo;
import df.digitalfix_ms_workorders.model.ordenTrabajo.DetalleOtServicio;
import df.digitalfix_ms_workorders.model.ordenTrabajo.OrdenTrabajo;
import df.digitalfix_ms_workorders.model.servicios.Servicio;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Filtros del listado de órdenes de trabajo como {@link Specification}: solo se agregan los que
 * vienen informados, así la consulta no arrastra condiciones del tipo "parámetro nulo o ...".
 */
public final class OrdenTrabajoSpecs {

    private static final char ESCAPE = '\\';

    private OrdenTrabajoSpecs() {
    }

    public static Specification<OrdenTrabajo> segun(FiltroOrdenTrabajo filtro) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (filtro.estado() != null) {
                condiciones.add(cb.equal(root.get("estado"), filtro.estado()));
            }
            if (filtro.idCliente() != null) {
                condiciones.add(cb.equal(root.get("cliente").get("idCliente"), filtro.idCliente()));
            }
            if (filtro.desde() != null) {
                condiciones.add(cb.greaterThanOrEqualTo(root.get("fechaIngreso"), filtro.desde().atStartOfDay()));
            }
            if (filtro.hasta() != null) {
                condiciones.add(cb.lessThan(root.get("fechaIngreso"), filtro.hasta().plusDays(1).atStartOfDay()));
            }
            String texto = filtro.textoNormalizado();
            if (texto != null) {
                condiciones.add(coincideTexto(root, query, cb, "%" + escaparComodines(texto) + "%"));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    // Número de OT, nombre del cliente o algún servicio de la orden (nombre en el catálogo o la
    // descripción guardada en el detalle), igual que buscaba antes la pantalla en el navegador.
    private static Predicate coincideTexto(Root<OrdenTrabajo> ot, CriteriaQuery<?> query, CriteriaBuilder cb, String patron) {
        Subquery<Long> serviciosConNombre = query.subquery(Long.class);
        Root<Servicio> servicio = serviciosConNombre.from(Servicio.class);
        serviciosConNombre.select(servicio.get("idServicio"))
                .where(cb.like(cb.lower(servicio.get("nombre")), patron, ESCAPE));

        Subquery<Long> detalles = query.subquery(Long.class);
        Root<DetalleOtServicio> detalle = detalles.from(DetalleOtServicio.class);
        detalles.select(detalle.get("idDetalleOtServicio"))
                .where(cb.equal(detalle.get("ordenTrabajo"), ot),
                        cb.or(cb.like(cb.lower(detalle.get("descripcionManoObra")), patron, ESCAPE),
                                detalle.get("idServicio").in(serviciosConNombre)));

        return cb.or(
                cb.like(ot.get("idOrdenTrabajo").cast(String.class), patron, ESCAPE),
                cb.like(cb.lower(ot.get("cliente").get("nombre")), patron, ESCAPE),
                cb.exists(detalles));
    }

    // "%" y "_" escritos por el usuario se buscan tal cual, no como comodines de LIKE.
    private static String escaparComodines(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
