package com.smartmaintenance.model;

import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.model.enums.Prioridad;
import com.smartmaintenance.model.enums.TipoMantenimiento;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad JPA: todo el trabajo de mantenimiento (tabla "ordenes_trabajo").
 * El historial de una máquina son sus órdenes, por eso no hay tabla de historial.
 */
@Entity
@Table(name = "ordenes_trabajo")
@Getter
@Setter
@NoArgsConstructor
public class OrdenTrabajo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Formato OT-AAAA-NNNN (también las preventivas que crea el evento diario). */
    @Column(nullable = false, unique = true, length = 20)
    private String numero;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "maquina_id")
    private Maquina maquina;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoMantenimiento tipo;

    /** Solo en las correctivas: la avería que la originó (como máximo una orden por avería, RN-05). */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "averia_id", unique = true)
    private Averia averia;

    /** Solo en las preventivas: el plan que la generó. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private PlanPreventivo plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_id")
    private Usuario tecnico;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Prioridad prioridad = Prioridad.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoOrden estado = EstadoOrden.PENDIENTE;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @Column(name = "fecha_prevista")
    private LocalDate fechaPrevista;

    @Column(name = "fecha_finalizacion")
    private LocalDateTime fechaFinalizacion;

    @Column(name = "minutos_empleados")
    private Integer minutosEmpleados;

    @Column(length = 2000)
    private String observaciones;

    /** Solo en las preventivas: si la revisión ha sido correcta. */
    @Column(name = "revision_correcta")
    private Boolean revisionCorrecta;

    /** Composición: los cambios de estado pertenecen a la orden. */
    @OneToMany(mappedBy = "orden", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha ASC")
    private List<CambioEstadoOrden> cambiosEstado = new ArrayList<>();

    /** Composición: los repuestos usados pertenecen a la orden. */
    @OneToMany(mappedBy = "orden", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RepuestoUsado> repuestosUsados = new ArrayList<>();

    /** RN-13: abierta y con la fecha prevista ya pasada. Se pinta en rojo en los listados. */
    public boolean isVencida() {
        return EstadoOrden.ABIERTOS.contains(estado) && fechaPrevista != null && fechaPrevista.isBefore(LocalDate.now());
    }
}
