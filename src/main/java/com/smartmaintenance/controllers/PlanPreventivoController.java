package com.smartmaintenance.controllers;

import com.smartmaintenance.dto.PlanDTO;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.PlanPreventivo;
import com.smartmaintenance.model.enums.Periodicidad;
import com.smartmaintenance.services.MaquinaService;
import com.smartmaintenance.services.PlanPreventivoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controlador de los planes preventivos (P11, CU-06). Solo administrador y encargado (SecurityConfig).
 * Rutas: GET /planes, GET|POST /planes/nuevo, GET|POST /planes/{id}/editar y POST /planes/{id}/desactivar.
 */
@Controller
@RequestMapping("/planes")
@RequiredArgsConstructor
public class PlanPreventivoController {

    private static final String VISTA_FORM = "planes/formPlanView";

    private final PlanPreventivoService planPreventivoService;
    private final MaquinaService maquinaService;

    /** Listado P11: los vencidos se pintan en rojo con los días de retraso (RN-13). */
    @GetMapping
    public String listar(Model model) {
        model.addAttribute("planes", planPreventivoService.listar());
        return "planes/listaPlanesView";
    }

    /** Formulario vacío de alta. */
    @GetMapping("/nuevo")
    public String formularioNuevo(Model model) {
        model.addAttribute("plan", new PlanDTO());
        cargarDesplegables(model, null);
        return VISTA_FORM;
    }

    /** Alta: si hay errores se repite el formulario; si va bien, PRG con mensaje flash. */
    @PostMapping("/nuevo")
    public String crear(@Valid @ModelAttribute("plan") PlanDTO dto, BindingResult errores,
                        Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                PlanPreventivo creado = planPreventivoService.crear(dto);
                flash.addFlashAttribute("mensaje", "Plan creado para " + creado.getMaquina().getCodigo());
                return "redirect:/planes";
            } catch (ReglaNegocioException ex) {
                errores.reject("reglaNegocio", ex.getMessage());
            }
        }
        cargarDesplegables(model, null);
        return VISTA_FORM;
    }

    /** Formulario de edición relleno con los datos del plan. */
    @GetMapping("/{id}/editar")
    public String formularioEditar(@PathVariable Long id, Model model) {
        model.addAttribute("plan", planPreventivoService.aDTO(id));
        cargarDesplegables(model, id);
        return VISTA_FORM;
    }

    @PostMapping("/{id}/editar")
    public String editar(@PathVariable Long id, @Valid @ModelAttribute("plan") PlanDTO dto, BindingResult errores,
                         Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                PlanPreventivo editado = planPreventivoService.editar(id, dto);
                flash.addFlashAttribute("mensaje", "Plan de " + editado.getMaquina().getCodigo() + " actualizado");
                return "redirect:/planes";
            } catch (ReglaNegocioException ex) {
                errores.reject("reglaNegocio", ex.getMessage());
            }
        }
        cargarDesplegables(model, id);
        return VISTA_FORM;
    }

    /** Baja lógica del plan. Si no se puede (orden abierta), se vuelve al listado con el error. */
    @PostMapping("/{id}/desactivar")
    public String desactivar(@PathVariable Long id, RedirectAttributes flash) {
        try {
            planPreventivoService.desactivar(id);
            flash.addFlashAttribute("mensaje", "Plan desactivado: ya no generará órdenes");
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/planes";
    }

    /**
     * Datos que necesita el formulario. En el alta, la lista de máquinas (sin las fuera de servicio, RN-03);
     * en la edición, el plan para mostrar su máquina, que no se puede cambiar.
     */
    private void cargarDesplegables(Model model, Long idPlan) {
        if (idPlan == null) {
            model.addAttribute("maquinas", maquinaService.listarDisponiblesParaTrabajo());
        } else {
            model.addAttribute("idPlan", idPlan);
            model.addAttribute("planActual", planPreventivoService.buscarPorId(idPlan));
        }
        model.addAttribute("tecnicos", planPreventivoService.tecnicosActivos());
        model.addAttribute("periodicidades", Periodicidad.values());
    }
}
