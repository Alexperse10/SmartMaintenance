package com.smartmaintenance.dto;

import com.smartmaintenance.model.enums.Prioridad;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DTO del formulario "Comunicar avería" (CU-03).
 * Solo lleva lo que escribe el usuario: quién la comunica, la fecha y el estado los pone el servicio.
 * La foto no va aquí: llega aparte como MultipartFile.
 */
@Data
public class AveriaDTO {

    @NotNull(message = "Elige la máquina")
    private Long maquinaId;

    @NotNull(message = "Elige la prioridad")
    private Prioridad prioridad = Prioridad.MEDIA;

    /** CU-03, flujo 3a: al menos 10 caracteres (la misma regla está en validacion.js). */
    @NotBlank(message = "Describe el problema")
    @Size(min = 10, max = 1000, message = "La descripción debe tener entre 10 y 1000 caracteres")
    private String descripcion;
}
