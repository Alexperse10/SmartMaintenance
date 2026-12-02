package com.smartmaintenance.controllers;

import com.smartmaintenance.dto.FinalizarOrdenDTO;
import com.smartmaintenance.dto.OrdenDTO;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Averia;
import com.smartmaintenance.model.OrdenTrabajo;
import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.model.enums.Prioridad;
import com.smartmaintenance.model.enums.TipoMantenimiento;
import com.smartmaintenance.services.AveriaService;
import com.smartmaintenance.services.MaquinaService;
import com.smartmaintenance.services.OrdenTrabajoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/**
 * Controlador de las órdenes de trabajo (pantallas P08, P09, P10 y P16).
 * Permisos por URL en SecurityConfig; el "solo las suyas" del técnico, en OrdenTrabajoService.
 */
@Controller
@RequestMapping("/ordenes")
@RequiredArgsConstructor
public class OrdenTrabajoController {

    private static final String VISTA_FORM = "ordenes/formOrdenView";
    private static final String VISTA_DETALLE = "ordenes/detalleOrdenView";

    private final OrdenTrabajoService ordenService;
    private final AveriaService averiaService;
    private final MaquinaService maquinaService;

    /** P09. Listado con filtros: ?estado=ABIERTAS|TODAS|PENDIENTE..., ?tipo=PREVENTIVO, ?tecnico=3. */
    @GetMapping
    public String listar(@RequestParam(defaultValue = "ABIERTAS") String estado,
                         @RequestParam(required = false) TipoMantenimiento tipo,
                         @RequestParam(required = false) Long tecnico,
                         Model model) {
        model.addAttribute("ordenes", ordenService.buscar(estadosDelFiltro(estado), tipo, tecnico));
        model.addAttribute("estados", EstadoOrden.values());
        model.addAttribute("tipos", TipoMantenimiento.values());
        model.addAttribute("tecnicos", ordenService.tecnicosActivos());
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroTipo", tipo);
        model.addAttribute("filtroTecnico", tecnico);
        return "ordenes/listaOrdenesView";
    }

    /** P16. "Mis órdenes" del técnico; con ?terminadas=true, las finalizadas y canceladas. */
    @GetMapping("/mias")
    public String misOrdenes(@RequestParam(defaultValue = "false") boolean terminadas, Authentication auth, Model model) {
        model.addAttribute("ordenes", ordenService.misOrdenes(auth.getName(), terminadas));
        model.addAttribute("terminadas", terminadas);
        return "ordenes/misOrdenesView";
    }

    /** P08. Formulario; desde una avería (?averia=id) copia su máquina, descripción y prioridad. */
    @GetMapping("/nueva")
    public String formularioNueva(@RequestParam(required = false) Long averia, Model model, RedirectAttributes flash) {
        OrdenDTO dto = new OrdenDTO();
        if (averia != null) {
            Averia a;
            try {
                a = ordenService.averiaParaNuevaOrden(averia);
            } catch (ReglaNegocioException ex) {
                flash.addFlashAttribute("error", ex.getMessage());
                return "redirect:/averias/" + averia;
            }
            dto.setDescripcion(a.getDescripcion());
            dto.setPrioridad(a.getPrioridad());
        }
        model.addAttribute("orden", dto);
        prepararFormulario(averia, model);
        return VISTA_FORM;
    }

    /** CU-05. Crear la orden; si va bien, al detalle de la orden creada (PRG). */
    @PostMapping("/nueva")
    public String crear(@RequestParam(required = false) Long averia,
                        @Valid @ModelAttribute("orden") OrdenDTO dto, BindingResult errores,
                        Authentication auth, Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                OrdenTrabajo creada = ordenService.crear(dto, averia, auth.getName());
                flash.addFlashAttribute("mensaje", "Orden " + creada.getNumero() + " creada ("
                        + creada.getEstado() + ")");
                return "redirect:/ordenes/" + creada.getId();
            } catch (ReglaNegocioException ex) {
                errores.reject("reglaNegocio", ex.getMessage());
            }
        }
        prepararFormulario(averia, model);
        return VISTA_FORM;
    }

    /** P10. Detalle: lo que se ve y los botones dependen del rol y del estado. */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Authentication auth, Model model) {
        prepararDetalle(id, auth, model);
        if (!model.containsAttribute("finalizar")) {
            model.addAttribute("finalizar", new FinalizarOrdenDTO());
        }
        return VISTA_DETALLE;
    }

    @PostMapping("/{id}/asignar")
    public String asignar(@PathVariable Long id, @RequestParam(required = false) Long tecnicoId,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaPrevista,
                          Authentication auth, RedirectAttributes flash) {
        return ejecutar(id, flash, "Técnico asignado", () -> ordenService.asignar(id, tecnicoId, fechaPrevista, auth.getName()));
    }

    @PostMapping("/{id}/empezar")
    public String empezar(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        return ejecutar(id, flash, "Orden en curso: la máquina queda EN MANTENIMIENTO",
                () -> ordenService.empezar(id, auth.getName()));
    }

    /**
     * CU-10. Si hay errores se vuelve a mostrar el detalle sin perder lo escrito.
     * El error de una regla va arriba de la página ("error"), porque el formulario puede no verse
     * (por ejemplo, si la orden ya no está EN_CURSO).
     */
    @PostMapping("/{id}/finalizar")
    public String finalizar(@PathVariable Long id, @Valid @ModelAttribute("finalizar") FinalizarOrdenDTO dto,
                            BindingResult errores, Authentication auth, Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                ordenService.finalizar(id, dto, auth.getName());
                flash.addFlashAttribute("mensaje", "Orden finalizada");
                return "redirect:/ordenes/" + id;
            } catch (ReglaNegocioException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        prepararDetalle(id, auth, model);
        return VISTA_DETALLE;
    }

    /** CU-15. Apuntar un repuesto usado; si no hay stock, el error dice cuántas unidades quedan (RN-14). */
    @PostMapping("/{id}/repuestos")
    public String registrarRepuesto(@PathVariable Long id, @RequestParam(required = false) Long repuestoId,
                                    @RequestParam(required = false) Integer cantidad,
                                    Authentication auth, RedirectAttributes flash) {
        try {
            flash.addFlashAttribute("mensaje", ordenService.registrarRepuesto(id, repuestoId, cantidad, auth.getName()));
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/ordenes/" + id;
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id, @RequestParam(required = false) String motivo,
                           Authentication auth, RedirectAttributes flash) {
        return ejecutar(id, flash, "Orden cancelada", () -> ordenService.cancelar(id, motivo, auth.getName()));
    }

    // ---------------------------------------------------------------- Métodos auxiliares

    /** Ejecuta una acción sencilla y vuelve al detalle con un mensaje de éxito o de error (PRG). */
    private String ejecutar(Long id, RedirectAttributes flash, String mensajeOk, Runnable accion) {
        try {
            accion.run();
            flash.addFlashAttribute("mensaje", mensajeOk);
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/ordenes/" + id;
    }

    private void prepararDetalle(Long id, Authentication auth, Model model) {
        model.addAttribute("orden", ordenService.buscarParaUsuario(id, auth.getName(), veTodas(auth)));
        model.addAttribute("historialEstados", ordenService.historial(id));
        model.addAttribute("repuestosUsados", ordenService.repuestosUsados(id));
        model.addAttribute("repuestos", ordenService.repuestosConStock());
        model.addAttribute("tecnicos", ordenService.tecnicosActivos());
        model.addAttribute("hoy", LocalDate.now());
    }

    private void prepararFormulario(Long averiaId, Model model) {
        if (averiaId != null) {
            model.addAttribute("averia", averiaService.buscarPorId(averiaId));
        } else {
            model.addAttribute("maquinas", maquinaService.listarDisponiblesParaTrabajo());
        }
        model.addAttribute("prioridades", Prioridad.values());
        model.addAttribute("tecnicos", ordenService.tecnicosActivos());
    }

    private Collection<EstadoOrden> estadosDelFiltro(String filtro) {
        if (filtro.equals("TODAS")) {
            return EnumSet.allOf(EstadoOrden.class);
        }
        try {
            return Set.of(EstadoOrden.valueOf(filtro));
        } catch (IllegalArgumentException ex) {
            return EstadoOrden.ABIERTOS;
        }
    }

    private boolean veTodas(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMINISTRADOR") || a.getAuthority().equals("ROLE_ENCARGADO"));
    }
}
