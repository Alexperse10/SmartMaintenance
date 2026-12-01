package com.smartmaintenance.exceptions;

import lombok.Getter;

/**
 * RN-05: la máquina ya tiene una avería abierta.
 * Es una ReglaNegocioException con un dato más, el id de la avería existente,
 * para que la vista pueda enlazar a ella (CU-03, flujo 4a).
 */
@Getter
public class AveriaAbiertaException extends ReglaNegocioException {

    private final Long averiaId;

    public AveriaAbiertaException(String mensaje, Long averiaId) {
        super(mensaje);
        this.averiaId = averiaId;
    }
}
