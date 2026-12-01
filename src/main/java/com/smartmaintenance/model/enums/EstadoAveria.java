package com.smartmaintenance.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Estados por los que pasa una avería (el aviso) y las transiciones permitidas:
 * PENDIENTE -> ASIGNADA -> EN_REPARACION -> RESUELTA -> CERRADA.
 * Los tres primeros cambios los provoca su orden de trabajo; el último lo hace el encargado (RN-10).
 * Si se cancela su orden (PENDIENTE o ASIGNADA), la avería pasa directamente a CERRADA: «no procede».
 */
public enum EstadoAveria {
    PENDIENTE, ASIGNADA, EN_REPARACION, RESUELTA, CERRADA;

    /** Abierta = todavía no resuelta. Solo puede haber una abierta por máquina (RN-05). */
    public static final Set<EstadoAveria> ABIERTOS = EnumSet.of(PENDIENTE, ASIGNADA, EN_REPARACION);

    /** Indica si desde este estado se puede pasar al estado "nuevo". */
    public boolean puedePasarA(EstadoAveria nuevo) {
        return switch (this) {
            case PENDIENTE -> nuevo == ASIGNADA || nuevo == CERRADA;
            case ASIGNADA -> nuevo == EN_REPARACION || nuevo == CERRADA;
            case EN_REPARACION -> nuevo == RESUELTA;
            case RESUELTA -> nuevo == CERRADA;
            case CERRADA -> false;
        };
    }
}
