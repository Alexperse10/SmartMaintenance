package com.smartmaintenance.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Gestión centralizada de errores: convierte las excepciones de los servicios
 * en páginas de error, para no repetir try/catch en cada controlador.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrado(RecursoNoEncontradoException ex, Model model) {
        model.addAttribute("mensaje", ex.getMessage());
        return "error/404";
    }

    /** Un parámetro de la URL con un valor imposible, por ejemplo /averias?prioridad=URGENTISIMA. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String parametroNoValido(MethodArgumentTypeMismatchException ex, Model model) {
        model.addAttribute("mensaje", "El valor «" + ex.getValue() + "» no es válido para " + ex.getName());
        return "error/400";
    }

    /** Un archivo mayor que spring.servlet.multipart.max-file-size: la petición se corta antes de llegar al controlador. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String archivoDemasiadoGrande(Model model) {
        model.addAttribute("mensaje", "El archivo es demasiado grande. La foto puede pesar como máximo 2 MB.");
        return "error/400";
    }
}
