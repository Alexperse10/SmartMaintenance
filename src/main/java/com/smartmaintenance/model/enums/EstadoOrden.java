package com.smartmaintenance.model.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Estados de una orden de trabajo y las transiciones permitidas (RN-07):
 * PENDIENTE -> ASIGNADA -> EN_CURSO -> FINALIZADA, y CANCELADA desde PENDIENTE o ASIGNADA.
 */
public enum EstadoOrden {
    PENDIENTE, ASIGNADA, EN_CURSO, FINALIZADA, CANCELADA;

    /** Una orden está "abierta" mientras queda trabajo por hacer (ni finalizada ni cancelada). */
    public static final Set<EstadoOrden> ABIERTOS = EnumSet.of(PENDIENTE, ASIGNADA, EN_CURSO);

    /** Indica si desde este estado se puede pasar al estado "nuevo". */
    public boolean puedePasarA(EstadoOrden nuevo) {
        return switch (this) {
            case PENDIENTE -> nuevo == ASIGNADA || nuevo == CANCELADA;
            case ASIGNADA -> nuevo == EN_CURSO || nuevo == CANCELADA;
            case EN_CURSO -> nuevo == FINALIZADA;
            case FINALIZADA, CANCELADA -> false;
        };
    }
}
