package com.smartmaintenance.dto;

import com.smartmaintenance.model.enums.Prioridad;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * DTO del formulario "Nueva orden de trabajo" (P08, CU-05).
 * Si la orden viene de una avería, la máquina la pone el servicio y maquinaId se ignora.
 */
@Data
public class OrdenDTO {

    /** Solo se usa al crear una orden sin avería. */
    private Long maquinaId;

    @NotNull(message = "Elige la prioridad")
    private Prioridad prioridad = Prioridad.MEDIA;

    /** CU-05, flujo 3b: no puede ser anterior a hoy. */
    @NotNull(message = "Indica la fecha prevista")
    @FutureOrPresent(message = "La fecha prevista no puede ser anterior a hoy")
    private LocalDate fechaPrevista = LocalDate.now();

    /** Opcional: sin técnico, la orden queda PENDIENTE (CU-05, flujo 3a). */
    private Long tecnicoId;

    @NotBlank(message = "Describe el trabajo a realizar")
    @Size(min = 10, max = 1000, message = "El trabajo a realizar debe tener entre 10 y 1000 caracteres")
    private String descripcion;
}
