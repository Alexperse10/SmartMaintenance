package com.smartmaintenance.model.enums;

/** Prioridad de una avería o de una orden de trabajo. */
public enum Prioridad {
    BAJA("Baja"), MEDIA("Media"), ALTA("Alta"), CRITICA("Crítica");

    /** Texto para mostrar en pantalla (el nombre del enum no lleva tildes). */
    private final String etiqueta;

    Prioridad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
