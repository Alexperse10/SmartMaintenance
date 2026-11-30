package com.smartmaintenance.services;

import com.smartmaintenance.dto.ResumenDTO;
import com.smartmaintenance.model.enums.EstadoAveria;
import com.smartmaintenance.model.enums.EstadoMaquina;
import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.repositories.AveriaRepository;
import com.smartmaintenance.repositories.MaquinaRepository;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import com.smartmaintenance.repositories.PlanPreventivoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;

/**
 * Capa de negocio de las estadísticas del dashboard.
 * Pendiente (finales de enero, U8): averías por mes, preventivo frente a correctivo,
 * averías por máquina, y el cálculo de MTTR y MTBF (RN-17).
 */
@Service
@RequiredArgsConstructor
public class EstadisticaService {

    private final MaquinaRepository maquinaRepository;
    private final AveriaRepository averiaRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final PlanPreventivoRepository planPreventivoRepository;

    @Transactional(readOnly = true)
    public ResumenDTO resumen() {
        return new ResumenDTO(
                maquinaRepository.count(),
                maquinaRepository.countByEstado(EstadoMaquina.OPERATIVA),
                maquinaRepository.countByEstado(EstadoMaquina.FUERA_DE_SERVICIO),
                averiaRepository.countByEstado(EstadoAveria.PENDIENTE),
                ordenTrabajoRepository.countByEstadoIn(EnumSet.of(EstadoOrden.PENDIENTE, EstadoOrden.ASIGNADA, EstadoOrden.EN_CURSO)),
                planPreventivoRepository.countByActivoTrueAndProximaRevisionBefore(LocalDate.now().plusDays(8)),
                0, // TODO RN-17: MTTR
                0  // TODO RN-17: MTBF
        );
    }
}
