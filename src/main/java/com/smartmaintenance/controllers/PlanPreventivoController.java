package com.smartmaintenance.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controlador de los planes preventivos (placeholder; se implementa en enero).
 * Rutas previstas: GET /planes, GET|POST /planes/nuevo, GET|POST /planes/{id}/editar, POST /planes/{id}/desactivar.
 */
@Controller
@RequestMapping("/planes")
public class PlanPreventivoController {

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("modulo", "Planes preventivos");
        return "enConstruccionView";
    }
}
