package com.smartmaintenance.repositories;

import com.smartmaintenance.model.PlanPreventivo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Capa de persistencia de los planes preventivos.
 * Las consultas que van a una vista cargan con @EntityGraph la máquina y el responsable.
 */
public interface PlanPreventivoRepository extends JpaRepository<PlanPreventivo, Long> {

    /** Listado P11: primero los activos y, dentro de ellos, los que vencen antes. */
    @EntityGraph(attributePaths = {"maquina", "responsable"})
    List<PlanPreventivo> findAllByOrderByActivoDescProximaRevisionAsc();

    /** Planes activos de una máquina: se muestran en su ficha y se desactivan si se da de baja. */
    List<PlanPreventivo> findByMaquinaIdAndActivoTrueOrderByProximaRevisionAsc(Long maquinaId);

    @EntityGraph(attributePaths = {"maquina", "responsable"})
    Optional<PlanPreventivo> findConDatosById(Long id);

    /** Planes que vencen antes de una fecha (avisos del dashboard). */
    long countByActivoTrueAndProximaRevisionBefore(LocalDate fecha);
}
