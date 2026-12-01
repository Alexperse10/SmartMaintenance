package com.smartmaintenance.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DTO del formulario "Finalizar orden" (P10, CU-10).
 * RN-09: el tiempo y las observaciones son obligatorios.
 */
@Data
public class FinalizarOrdenDTO {

    @NotNull(message = "Indica el tiempo empleado")
    @Min(value = 1, message = "El tiempo empleado debe ser al menos 1 minuto")
    @Max(value = 10_000, message = "Revisa el tiempo: más de 10.000 minutos")
    private Integer minutos;

    @NotBlank(message = "Escribe las observaciones del trabajo realizado")
    @Size(max = 2000, message = "Máximo 2000 caracteres")
    private String observaciones;

    /** Solo en las preventivas (el servicio lo exige si la orden es preventiva). */
    private Boolean revisionCorrecta;
}
