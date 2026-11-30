package com.smartmaintenance.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Entidad JPA: tabla intermedia entre una orden y los repuestos que consume. */
@Entity
@Table(name = "repuestos_usados")
@Getter
@Setter
@NoArgsConstructor
public class RepuestoUsado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "orden_id")
    private OrdenTrabajo orden;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "repuesto_id")
    private Repuesto repuesto;

    @Column(nullable = false)
    private int cantidad;
}
