package com.smartmaintenance.controllers;

import com.smartmaintenance.dto.MaquinaDTO;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.services.MaquinaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador de las máquinas (módulo de ejemplo de la estructura completa):
 * recibe la petición, llama a MaquinaService y elige la vista. No contiene reglas de negocio.
 */
@Controller
@RequestMapping("/maquinas")
@RequiredArgsConstructor
public class MaquinaController {

    private final MaquinaService maquinaService;

    /** Listado (todos los roles). */
    @GetMapping
    public String listar(Model model) {
        model.addAttribute("maquinas", maquinaService.listar());
        return "maquinas/listaMaquinasView";
    }

    /** Ficha + historial (todos los roles). */
    @GetMapping("/{id}")
    public String ficha(@PathVariable Long id, Model model) {
        model.addAttribute("maquina", maquinaService.buscarPorId(id));
        model.addAttribute("historial", maquinaService.historial(id));
        return "maquinas/fichaMaquinaView";
    }

    /** Formulario vacío (solo administrador, ver SecurityConfig). */
    @GetMapping("/nueva")
    public String formularioNueva(Model model) {
        model.addAttribute("maquina", new MaquinaDTO());
        return "maquinas/formMaquinaView";
    }

    /**
     * Alta. Si hay errores se vuelve a mostrar el formulario con los datos;
     * si va bien se aplica Post/Redirect/Get con un mensaje flash.
     */
    @PostMapping("/nueva")
    public String crear(@Valid @ModelAttribute("maquina") MaquinaDTO dto, BindingResult errores,
                        RedirectAttributes flash) {
        if (errores.hasErrors()) {
            return "maquinas/formMaquinaView";
        }
        try {
            Maquina creada = maquinaService.crear(dto);
            flash.addFlashAttribute("mensaje", "Máquina " + creada.getCodigo() + " creada correctamente");
            return "redirect:/maquinas/" + creada.getId();
        } catch (ReglaNegocioException ex) {
            errores.reject("reglaNegocio", ex.getMessage());
            return "maquinas/formMaquinaView";
        }
    }

    /** Baja lógica (RN-02). */
    @PostMapping("/{id}/baja")
    public String darDeBaja(@PathVariable Long id, RedirectAttributes flash) {
        maquinaService.darDeBaja(id);
        flash.addFlashAttribute("mensaje", "Máquina dada de baja");
        return "redirect:/maquinas/" + id;
    }
}
