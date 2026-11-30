package com.smartmaintenance.exceptions;

/**
 * La lanza un servicio cuando una operación incumple una regla de negocio
 * (código repetido, cambio de estado no permitido, stock insuficiente...).
 * El controlador la captura y vuelve a mostrar el formulario con el mensaje.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
