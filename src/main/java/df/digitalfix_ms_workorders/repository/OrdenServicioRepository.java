package df.digitalfix_ms_workorders.repository;

import df.digitalfix_ms_workorders.model.ordenServicio.OrdenServicio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrdenServicioRepository extends JpaRepository<OrdenServicio, Long>, JpaSpecificationExecutor<OrdenServicio> {

    @Override
    @EntityGraph(attributePaths = {"cliente", "detalles"})
    Optional<OrdenServicio> findById(Long id);

    // Solo el cliente: con la colección "detalles" Hibernate paginaría en memoria. Los detalles
    // llegan por lotes (default_batch_fetch_size).
    @Override
    @EntityGraph(attributePaths = "cliente")
    Page<OrdenServicio> findAll(Specification<OrdenServicio> filtro, Pageable pagina);
}
