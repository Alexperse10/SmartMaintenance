package com.smartmaintenance.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas de las validaciones del formulario de máquina (RN-01). */
class MaquinaDTOTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private MaquinaDTO maquinaConCodigo(String codigo) {
        MaquinaDTO dto = new MaquinaDTO();
        dto.setCodigo(codigo);
        dto.setNombre("Prensa hidráulica");
        return dto;
    }

    @Test
    void codigoCorrecto() {
        assertTrue(validator.validate(maquinaConCodigo("MAQ-0001")).isEmpty());
    }

    @Test
    void codigosIncorrectos() {
        assertFalse(validator.validate(maquinaConCodigo("MAQ-1")).isEmpty());
        assertFalse(validator.validate(maquinaConCodigo("maq-0001")).isEmpty());
        assertFalse(validator.validate(maquinaConCodigo("MAQ0001")).isEmpty());
        assertFalse(validator.validate(maquinaConCodigo("")).isEmpty());
    }
}
