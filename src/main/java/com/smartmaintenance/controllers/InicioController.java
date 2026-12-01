package com.smartmaintenance.controllers;

import com.smartmaintenance.services.EstadisticaService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Login, redirección inicial según el rol, dashboard y página de acceso denegado. */
@Controller
@RequiredArgsConstructor
public class InicioController {

    private final EstadisticaService estadisticaService;

    @GetMapping("/login")
    public String login() {
        return "loginView";
    }

    /** Cada rol tiene su pantalla inicial (análisis, apartado 6.1). */
    @GetMapping("/")
    public String inicio(Authentication auth) {
        if (tieneRol(auth, "ROLE_ADMINISTRADOR") || tieneRol(auth, "ROLE_ENCARGADO")) {
            return "redirect:/dashboard";
        }
        if (tieneRol(auth, "ROLE_TECNICO")) {
            return "redirect:/ordenes/mias";
        }
        return "redirect:/averias/mias";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("resumen", estadisticaService.resumen());
        return "dashboard/dashboardView";
    }

    /**
     * Spring Security reenvía aquí (forward) cuando se deniega una petición, manteniendo su método:
     * por eso acepta GET y POST. Si solo aceptara GET, un POST denegado daría 405 en vez de 403.
     */
    @RequestMapping("/acceso-denegado")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accesoDenegado() {
        return "error/403";
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(rol));
    }
}
