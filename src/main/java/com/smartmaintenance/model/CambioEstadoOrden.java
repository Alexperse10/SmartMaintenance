package com.smartmaintenance.model;

import com.smartmaintenance.model.enums.EstadoOrden;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Entidad JPA: registro de un cambio de estado de una orden (RN-08). */
@Entity
@Table(name = "cambios_estado_orden")
@Getter
@Setter
@NoArgsConstructor
public class CambioEstadoOrden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "orden_id")
    private OrdenTrabajo orden;

    /** Quién hizo el cambio. NULL = el sistema (el evento diario que crea las órdenes preventivas, RN-12). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", length = 12)
    private EstadoOrden estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, length = 12)
    private EstadoOrden estadoNuevo;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();
}
