package com.smartmaintenance.repositories;

import com.smartmaintenance.model.PlanPreventivo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

/** Capa de persistencia de los planes preventivos. */
public interface PlanPreventivoRepository extends JpaRepository<PlanPreventivo, Long> {

    List<PlanPreventivo> findByActivoTrueOrderByProximaRevisionAsc();

    /** Planes que vencen antes de una fecha (avisos del dashboard). */
    long countByActivoTrueAndProximaRevisionBefore(LocalDate fecha);
}
