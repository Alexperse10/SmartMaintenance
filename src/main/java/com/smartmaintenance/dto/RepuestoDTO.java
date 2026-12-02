package com.smartmaintenance.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

/**
 * DTO del formulario de repuesto (CU-14).
 * El stock solo se usa en el alta (stock inicial); después cambia con las entradas
 * y con el consumo en las órdenes (trigger trg_descontar_stock), nunca editándolo a mano.
 */
@Data
public class RepuestoDTO {

    /** Referencia: mayúsculas, números y guiones (REP-0001, ROD-6204...). Misma regex en el HTML. */
    @NotBlank(message = "La referencia es obligatoria")
    @Pattern(regexp = "^[A-Z0-9-]{3,20}$", message = "Solo mayúsculas, números y guiones (3 a 20)")
    private String codigo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 200, message = "Máximo 200 caracteres")
    private String descripcion;

    /** Solo en el alta. Es Integer (no int) para que un campo vacío llegue como null y se pueda avisar. */
    @Min(value = 0, message = "El stock no puede ser negativo")
    @Max(value = 100000, message = "Máximo 100000")
    private Integer stock;

    @NotNull(message = "El stock mínimo es obligatorio")
    @Min(value = 0, message = "El stock mínimo no puede ser negativo")
    @Max(value = 100000, message = "Máximo 100000")
    private Integer stockMinimo;

    /** Precio por unidad en euros, con 2 decimales como mucho (columna DECIMAL(10,2)). */
    @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Como mucho 2 decimales")
    private BigDecimal precio;

    @Size(max = 100, message = "Máximo 100 caracteres")
    private String proveedor;
}
