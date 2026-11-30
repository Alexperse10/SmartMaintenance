package com.smartmaintenance.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controlador de las órdenes de trabajo (placeholder; se implementa en diciembre - enero).
 * Rutas previstas: GET /ordenes, GET /ordenes/mias, GET|POST /ordenes/nueva?averia={id}, GET /ordenes/{id},
 * POST /ordenes/{id}/asignar, /empezar, /finalizar, /repuestos y /cancelar.
 */
@Controller
@RequestMapping("/ordenes")
public class OrdenTrabajoController {

    @GetMapping({"", "/mias"})
    public String listar(Model model) {
        model.addAttribute("modulo", "Órdenes de trabajo");
        return "enConstruccionView";
    }
}
