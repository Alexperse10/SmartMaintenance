package com.smartmaintenance.controllers;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Añade a TODAS las vistas el email y el rol del usuario conectado.
 * El menú lateral (fragments.html) los usa para mostrar solo las opciones de ese rol.
 */
@ControllerAdvice
public class ModeloComunAdvice {

    @ModelAttribute("usuarioActual")
    public String usuarioActual(Authentication auth) {
        return conectado(auth) ? auth.getName() : null;
    }

    /** Devuelve "ADMINISTRADOR", "ENCARGADO", "TECNICO", "OPERARIO" o null. */
    @ModelAttribute("rol")
    public String rol(Authentication auth) {
        if (!conectado(auth)) {
            return null;
        }
        return auth.getAuthorities().stream()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .findFirst()
                .orElse(null);
    }

    private boolean conectado(Authentication auth) {
        return auth != null && !(auth instanceof AnonymousAuthenticationToken);
    }
}
