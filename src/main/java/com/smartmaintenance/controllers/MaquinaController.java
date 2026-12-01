package com.smartmaintenance.controllers;

import com.smartmaintenance.dto.MaquinaDTO;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.model.enums.EstadoMaquina;
import com.smartmaintenance.services.MaquinaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador de las máquinas: recibe la petición, llama a MaquinaService y elige la vista.
 * No contiene reglas de negocio. Los permisos por rol están en SecurityConfig.
 */
@Controller
@RequestMapping("/maquinas")
@RequiredArgsConstructor
public class MaquinaController {

    private static final String VISTA_FORM = "maquinas/formMaquinaView";

    private final MaquinaService maquinaService;

    /**
     * Listado (todos los roles). Filtro opcional por estado: /maquinas?estado=AVERIADA.
     * Spring convierte el texto del parámetro en el enum EstadoMaquina automáticamente.
     */
    @GetMapping
    public String listar(@RequestParam(required = false) EstadoMaquina estado, Model model) {
        model.addAttribute("maquinas", maquinaService.listar(estado));
        model.addAttribute("estados", EstadoMaquina.values());
        model.addAttribute("estadoSeleccionado", estado);
        return "maquinas/listaMaquinasView";
    }

    /** Ficha + historial (todos los roles). */
    @GetMapping("/{id}")
    public String ficha(@PathVariable Long id, Model model) {
        model.addAttribute("maquina", maquinaService.buscarPorId(id));
        model.addAttribute("historial", maquinaService.historial(id));
        model.addAttribute("planes", maquinaService.planes(id));
        return "maquinas/fichaMaquinaView";
    }

    /** Formulario vacío de alta (solo administrador). */
    @GetMapping("/nueva")
    public String formularioNueva(Model model) {
        model.addAttribute("maquina", new MaquinaDTO());
        return VISTA_FORM;
    }

    /**
     * Alta. Si hay errores se vuelve a mostrar el formulario con los datos;
     * si va bien se aplica Post/Redirect/Get con un mensaje flash.
     */
    @PostMapping("/nueva")
    public String crear(@Valid @ModelAttribute("maquina") MaquinaDTO dto, BindingResult errores,
                        RedirectAttributes flash) {
        if (errores.hasErrors()) {
            return VISTA_FORM;
        }
        try {
            Maquina creada = maquinaService.crear(dto);
            flash.addFlashAttribute("mensaje", "Máquina " + creada.getCodigo() + " creada correctamente");
            return "redirect:/maquinas/" + creada.getId();
        } catch (ReglaNegocioException ex) {
            errores.reject("reglaNegocio", ex.getMessage());
            return VISTA_FORM;
        }
    }

    /** Formulario de edición relleno con los datos actuales (solo administrador). */
    @GetMapping("/{id}/editar")
    public String formularioEditar(@PathVariable Long id, Model model) {
        model.addAttribute("maquina", maquinaService.aDTO(id));
        model.addAttribute("idMaquina", id);
        return VISTA_FORM;
    }

    /** Edición: mismo esquema que el alta (validar, llamar al servicio, PRG). */
    @PostMapping("/{id}/editar")
    public String editar(@PathVariable Long id, @Valid @ModelAttribute("maquina") MaquinaDTO dto,
                         BindingResult errores, Model model, RedirectAttributes flash) {
        model.addAttribute("idMaquina", id);
        if (errores.hasErrors()) {
            return VISTA_FORM;
        }
        try {
            Maquina editada = maquinaService.editar(id, dto);
            flash.addFlashAttribute("mensaje", "Máquina " + editada.getCodigo() + " actualizada");
            return "redirect:/maquinas/" + id;
        } catch (ReglaNegocioException ex) {
            errores.reject("reglaNegocio", ex.getMessage());
            return VISTA_FORM;
        }
    }

    /** Baja lógica (RN-02). Si no se puede, se vuelve a la ficha con el mensaje de error. */
    @PostMapping("/{id}/baja")
    public String darDeBaja(@PathVariable Long id, RedirectAttributes flash) {
        try {
            maquinaService.darDeBaja(id);
            flash.addFlashAttribute("mensaje", "Máquina dada de baja");
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/maquinas/" + id;
    }
}
