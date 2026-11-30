package com.smartmaintenance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * DTO del formulario de máquina: solo los campos que el usuario rellena, con sus validaciones.
 * Así la vista nunca trabaja directamente con la entidad Maquina.
 */
@Data
public class MaquinaDTO {

    /** RN-01: formato MAQ-0000 (la misma regex se usa en validacion.js). */
    @NotBlank(message = "El código es obligatorio")
    @Pattern(regexp = "^MAQ-\\d{4}$", message = "El código debe tener el formato MAQ-0000")
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombre;

    @Size(max = 80)
    private String fabricante;

    @Size(max = 80)
    private String modelo;

    @Pattern(regexp = "^$|^[A-Z0-9-]{4,50}$", message = "Solo mayúsculas, números y guiones (4 a 50)")
    private String numeroSerie;

    @Size(max = 100)
    private String ubicacion;

    @PastOrPresent(message = "La fecha de instalación no puede ser futura")
    private LocalDate fechaInstalacion;

    @Size(max = 1000)
    private String descripcion;
}
