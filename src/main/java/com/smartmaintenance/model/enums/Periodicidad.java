package com.smartmaintenance.model.enums;

/**
 * Cada cuánto se repite un plan preventivo.
 * Guarda los días para calcular la próxima revisión (RN-11).
 */
public enum Periodicidad {
    SEMANAL(7), MENSUAL(30), TRIMESTRAL(90), SEMESTRAL(180), ANUAL(365);

    private final int dias;

    Periodicidad(int dias) {
        this.dias = dias;
    }

    public int getDias() {
        return dias;
    }
}
