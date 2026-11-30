package com.smartmaintenance.model;

import com.smartmaintenance.model.enums.EstadoMaquina;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Entidad JPA: un equipo industrial (tabla "maquinas").
 * Solo guarda datos; la lógica (cambios de estado, validaciones) está en MaquinaService.
 */
@Entity
@Table(name = "maquinas")
@Getter
@Setter
@NoArgsConstructor
public class Maquina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Formato MAQ-0000 (RN-01). */
    @Column(nullable = false, unique = true, length = 8)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 80)
    private String fabricante;

    @Column(length = 80)
    private String modelo;

    @Column(name = "numero_serie", unique = true, length = 50)
    private String numeroSerie;

    @Column(length = 100)
    private String ubicacion;

    @Column(name = "fecha_instalacion")
    private LocalDate fechaInstalacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoMaquina estado = EstadoMaquina.OPERATIVA;

    @Column(length = 1000)
    private String descripcion;

    /** Ruta del archivo de la foto (opcional). */
    private String foto;
}
