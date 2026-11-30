package com.smartmaintenance.services;

import com.smartmaintenance.model.PlanPreventivo;
import com.smartmaintenance.repositories.PlanPreventivoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Capa de negocio de los planes preventivos (enero).
 * Las órdenes preventivas las crea el evento diario de MySQL (db/triggers_eventos.sql, RN-12).
 * Por implementar: crear, editar y desactivar planes.
 */
@Service
@RequiredArgsConstructor
public class PlanPreventivoService {

    private final PlanPreventivoRepository planPreventivoRepository;

    @Transactional(readOnly = true)
    public List<PlanPreventivo> listarActivos() {
        return planPreventivoRepository.findByActivoTrueOrderByProximaRevisionAsc();
    }

    /** RN-11: próxima revisión = fecha de la última + días de la periodicidad. */
    public LocalDate calcularProximaRevision(PlanPreventivo plan, LocalDate ultimaRevision) {
        return ultimaRevision.plusDays(plan.getPeriodicidad().getDias());
    }
}
