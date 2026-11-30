package com.smartmaintenance.exceptions;

/** La lanza un servicio cuando se pide algo que no existe (por ejemplo /maquinas/999). Se muestra como 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
