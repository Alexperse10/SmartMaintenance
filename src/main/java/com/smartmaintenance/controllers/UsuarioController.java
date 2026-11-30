package com.smartmaintenance.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controlador de la gestión de usuarios (placeholder; enero, U7).
 * Rutas previstas: GET /usuarios, GET|POST /usuarios/nuevo, GET|POST /usuarios/{id}/editar, POST /usuarios/{id}/desactivar.
 */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("modulo", "Usuarios");
        return "enConstruccionView";
    }
}
