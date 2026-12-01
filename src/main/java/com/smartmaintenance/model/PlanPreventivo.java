package com.smartmaintenance.model;

import com.smartmaintenance.model.enums.Periodicidad;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Entidad JPA: revisión periódica de una máquina (tabla "planes_preventivos").
 * El evento diario de MySQL crea sus órdenes preventivas (RN-12).
 */
@Entity
@Table(name = "planes_preventivos")
@Getter
@Setter
@NoArgsConstructor
public class PlanPreventivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "maquina_id")
    private Maquina maquina;

    /** Técnico responsable (opcional). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsable_id")
    private Usuario responsable;

    @Column(nullable = false, length = 1000)
    private String tareas;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Periodicidad periodicidad;

    @Column(name = "ultima_revision")
    private LocalDate ultimaRevision;

    @Column(name = "proxima_revision", nullable = false)
    private LocalDate proximaRevision;

    private boolean activo = true;

    /**
     * RN-13: un plan activo cuya próxima revisión ya ha pasado está vencido (se pinta en rojo).
     * No es una columna: se calcula cada vez a partir de la fecha de hoy.
     */
    public boolean isVencido() {
        return activo && proximaRevision != null && proximaRevision.isBefore(LocalDate.now());
    }

    /** Días que lleva vencido (0 si no lo está). ChronoUnit.DAYS.between cuenta los días entre dos fechas. */
    public long getDiasRetraso() {
        return isVencido() ? ChronoUnit.DAYS.between(proximaRevision, LocalDate.now()) : 0;
    }
}
