package com.smartmaintenance.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controlador del inventario de repuestos (placeholder; fase 2).
 * Rutas previstas: GET /repuestos, GET|POST /repuestos/nuevo, /repuestos/{id}/editar, /repuestos/{id}/entrada.
 */
@Controller
@RequestMapping("/repuestos")
public class RepuestoController {

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("modulo", "Repuestos");
        return "enConstruccionView";
    }
}
