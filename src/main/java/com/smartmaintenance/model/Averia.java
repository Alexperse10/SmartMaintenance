package com.smartmaintenance.model;

import com.smartmaintenance.model.enums.EstadoAveria;
import com.smartmaintenance.model.enums.Prioridad;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Entidad JPA: el AVISO de un problema en una máquina (tabla "averias").
 * No contiene el trabajo de reparación: eso está en su OrdenTrabajo correctiva.
 */
@Entity
@Table(name = "averias")
@Getter
@Setter
@NoArgsConstructor
public class Averia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "maquina_id")
    private Maquina maquina;

    /** Usuario que comunica la avería (normalmente un operario). */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "comunicada_por_id")
    private Usuario comunicadaPor;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(name = "fecha_incidencia", nullable = false)
    private LocalDateTime fechaIncidencia = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Prioridad prioridad = Prioridad.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAveria estado = EstadoAveria.PENDIENTE;

    private String foto;
}
