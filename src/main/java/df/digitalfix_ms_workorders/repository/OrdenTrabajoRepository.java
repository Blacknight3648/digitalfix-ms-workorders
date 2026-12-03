package df.digitalfix_ms_workorders.repository;

import df.digitalfix_ms_workorders.enums.EstadoOrden;
import df.digitalfix_ms_workorders.model.ordenTrabajo.OrdenTrabajo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// El EntityGraph trae el cliente en la misma consulta para evitar N+1 al armar las respuestas.
// En el listado paginado solo el cliente (relación a uno): si se trajera una colección, Hibernate
// cargaría todas las filas y paginaría en memoria. Los detalles llegan por lotes (default_batch_fetch_size).
@Repository
public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long>, JpaSpecificationExecutor<OrdenTrabajo> {

    @Override
    @EntityGraph(attributePaths = "cliente")
    Optional<OrdenTrabajo> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "cliente")
    Page<OrdenTrabajo> findAll(Specification<OrdenTrabajo> filtro, Pageable pagina);

    // Órdenes de un cliente para el portal ("Mis órdenes"): pocas por cliente, sin paginar.
    @EntityGraph(attributePaths = "cliente")
    List<OrdenTrabajo> findByCliente_IdClienteOrderByFechaIngresoDesc(Long idCliente);

    interface ConteoPorEstado {
        EstadoOrden getEstado();

        long getTotal();
    }

    @Query("select o.estado as estado, count(o) as total from OrdenTrabajo o group by o.estado")
    List<ConteoPorEstado> contarPorEstado();
}
