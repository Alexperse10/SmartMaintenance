package com.smartmaintenance.repositories;

import com.smartmaintenance.model.OrdenTrabajo;
import com.smartmaintenance.model.enums.EstadoOrden;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Capa de persistencia de las órdenes de trabajo. */
public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long> {

    /**
     * Historial de una máquina = sus órdenes, de la más reciente a la más antigua.
     * @EntityGraph carga también el técnico en la misma consulta, para poder mostrarlo en la vista.
     */
    @EntityGraph(attributePaths = "tecnico")
    List<OrdenTrabajo> findByMaquinaIdOrderByFechaCreacionDesc(Long maquinaId);

    /** "Mis órdenes" del técnico (RN-15). */
    List<OrdenTrabajo> findByTecnicoEmailAndEstadoInOrderByFechaPrevistaAsc(String email, Collection<EstadoOrden> estados);

    long countByEstadoIn(Collection<EstadoOrden> estados);

    /** La orden correctiva de una avería (como mucho hay una, RN-05), con su técnico. */
    @EntityGraph(attributePaths = "tecnico")
    Optional<OrdenTrabajo> findByAveriaId(Long averiaId);

    /** Órdenes de una máquina en ciertos estados (para no dar de baja una máquina con trabajo abierto). */
    long countByMaquinaIdAndEstadoIn(Long maquinaId, Collection<EstadoOrden> estados);
}
