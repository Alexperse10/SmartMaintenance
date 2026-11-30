package com.smartmaintenance.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controlador de las averías (placeholder; se implementa en diciembre - enero).
 * Rutas previstas: GET /averias, GET /averias/mias, GET|POST /averias/nueva?maquina={id},
 * GET /averias/{id}, POST /averias/{id}/cerrar.
 */
@Controller
@RequestMapping("/averias")
public class AveriaController {

    @GetMapping({"", "/mias"})
    public String listar(Model model) {
        model.addAttribute("modulo", "Averías");
        return "enConstruccionView";
    }
}
