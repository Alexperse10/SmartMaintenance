package com.smartmaintenance.dto;

import com.smartmaintenance.model.enums.Periodicidad;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * DTO del formulario de plan preventivo (P11, CU-06).
 * La última revisión no aparece: solo la cambia el sistema al finalizar una orden preventiva (RN-11).
 */
@Data
public class PlanDTO {

    /** Solo se usa al crear: en la edición la máquina no se cambia. */
    private Long maquinaId;

    /** Opcional: sin responsable, el evento crea las órdenes PENDIENTES (RN-12). */
    private Long responsableId;

    @NotBlank(message = "Describe las tareas de la revisión")
    @Size(min = 10, max = 1000, message = "Las tareas deben tener entre 10 y 1000 caracteres")
    private String tareas;

    @NotNull(message = "Elige la periodicidad")
    private Periodicidad periodicidad = Periodicidad.MENSUAL;

    /**
     * Fecha de la primera revisión (o la siguiente, al editar).
     * Que no sea anterior a hoy lo comprueba el servicio: al editar un plan vencido
     * se puede guardar sin cambiar su fecha.
     */
    @NotNull(message = "Indica la fecha de la próxima revisión")
    private LocalDate proximaRevision = LocalDate.now();
}
