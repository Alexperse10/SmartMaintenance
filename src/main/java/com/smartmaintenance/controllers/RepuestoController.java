package com.smartmaintenance.controllers;

import com.smartmaintenance.dto.RepuestoDTO;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Repuesto;
import com.smartmaintenance.services.RepuestoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador del almacén de repuestos (CU-14, pantalla P12).
 * Ver el listado: administrador, encargado y técnico. Modificar: solo el administrador (SecurityConfig).
 */
@Controller
@RequestMapping("/repuestos")
@RequiredArgsConstructor
public class RepuestoController {

    private static final String VISTA_FORM = "repuestos/formRepuestoView";

    private final RepuestoService repuestoService;

    /** P12. Listado; con ?bajo=true, solo los repuestos en el mínimo o por debajo (RN-14). */
    @GetMapping
    public String listar(@RequestParam(defaultValue = "false") boolean bajo, Model model) {
        model.addAttribute("repuestos", repuestoService.listar(bajo));
        model.addAttribute("soloStockBajo", bajo);
        return "repuestos/listaRepuestosView";
    }

    @GetMapping("/nuevo")
    public String formularioNuevo(Model model) {
        model.addAttribute("repuesto", new RepuestoDTO());
        return VISTA_FORM;
    }

    /** Alta: validar, llamar al servicio y PRG (como en máquinas). */
    @PostMapping("/nuevo")
    public String crear(@Valid @ModelAttribute("repuesto") RepuestoDTO dto, BindingResult errores,
                        RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                Repuesto creado = repuestoService.crear(dto);
                flash.addFlashAttribute("mensaje", "Repuesto " + creado.getCodigo() + " creado");
                return "redirect:/repuestos";
            } catch (ReglaNegocioException ex) {
                errores.reject("reglaNegocio", ex.getMessage());
            }
        }
        return VISTA_FORM;
    }

    @GetMapping("/{id}/editar")
    public String formularioEditar(@PathVariable Long id, Model model) {
        model.addAttribute("repuesto", repuestoService.aDTO(id));
        model.addAttribute("idRepuesto", id);
        return VISTA_FORM;
    }

    @PostMapping("/{id}/editar")
    public String editar(@PathVariable Long id, @Valid @ModelAttribute("repuesto") RepuestoDTO dto,
                         BindingResult errores, Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                Repuesto editado = repuestoService.editar(id, dto);
                flash.addFlashAttribute("mensaje", "Repuesto " + editado.getCodigo() + " actualizado");
                return "redirect:/repuestos";
            } catch (ReglaNegocioException ex) {
                errores.reject("reglaNegocio", ex.getMessage());
            }
        }
        model.addAttribute("idRepuesto", id);
        dto.setStock(repuestoService.buscarPorId(id).getStock()); // el stock se muestra, pero no llega del formulario
        return VISTA_FORM;
    }

    /** Entrada de stock desde la fila del listado: suma las unidades recibidas. */
    @PostMapping("/{id}/entrada")
    public String entrada(@PathVariable Long id, @RequestParam(required = false) Integer cantidad,
                          RedirectAttributes flash) {
        try {
            Repuesto r = repuestoService.registrarEntrada(id, cantidad);
            flash.addFlashAttribute("mensaje", "Entrada de " + cantidad + " unidades de " + r.getCodigo()
                    + ". Stock actual: " + r.getStock());
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/repuestos";
    }
}
