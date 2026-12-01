package com.smartmaintenance.controllers;

import com.smartmaintenance.dto.AveriaDTO;
import com.smartmaintenance.exceptions.AveriaAbiertaException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Averia;
import com.smartmaintenance.model.enums.EstadoAveria;
import com.smartmaintenance.model.enums.Prioridad;
import com.smartmaintenance.services.AveriaService;
import com.smartmaintenance.services.FotoService;
import com.smartmaintenance.services.MaquinaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/**
 * Controlador de las averías (pantallas P06, P07 y P15).
 * Los permisos por URL están en SecurityConfig; el "solo las suyas" del operario, en AveriaService.
 */
@Controller
@RequestMapping("/averias")
@RequiredArgsConstructor
public class AveriaController {

    private static final String VISTA_FORM = "averias/formAveriaView";

    private final AveriaService averiaService;
    private final MaquinaService maquinaService;
    private final FotoService fotoService;

    /**
     * P06. Listado del encargado. Filtros opcionales: ?estado=ABIERTAS|TODAS|PENDIENTE...,
     * ?prioridad=ALTA y ?maquina=3. Por defecto, solo las abiertas.
     */
    @GetMapping
    public String listar(@RequestParam(defaultValue = "ABIERTAS") String estado,
                         @RequestParam(required = false) Prioridad prioridad,
                         @RequestParam(required = false) Long maquina,
                         Model model) {
        model.addAttribute("averias", averiaService.buscar(estadosDelFiltro(estado), prioridad, maquina));
        model.addAttribute("estados", EstadoAveria.values());
        model.addAttribute("prioridades", Prioridad.values());
        model.addAttribute("maquinas", maquinaService.listar(null));
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroPrioridad", prioridad);
        model.addAttribute("filtroMaquina", maquina);
        return "averias/listaAveriasView";
    }

    /** "Mis averías" del operario (RN-15). */
    @GetMapping("/mias")
    public String misAverias(Authentication auth, Model model) {
        model.addAttribute("averias", averiaService.misAverias(auth.getName()));
        return "averias/misAveriasView";
    }

    /** P15. Formulario; si llega ?maquina=id (desde la ficha) la máquina ya viene elegida. */
    @GetMapping("/nueva")
    public String formularioNueva(@RequestParam(required = false) Long maquina, Model model) {
        AveriaDTO dto = new AveriaDTO();
        dto.setMaquinaId(maquina);
        model.addAttribute("averia", dto);
        prepararFormulario(model);
        return VISTA_FORM;
    }

    /**
     * Comunicar avería. La foto llega aparte (el formulario es multipart/form-data).
     * Si va bien: el operario vuelve a "Mis averías" y el encargado, al detalle (CU-03).
     */
    @PostMapping("/nueva")
    public String comunicar(@Valid @ModelAttribute("averia") AveriaDTO dto, BindingResult errores,
                            @RequestParam(required = false) MultipartFile foto,
                            Authentication auth, Model model, RedirectAttributes flash) {
        if (errores.hasErrors()) {
            prepararFormulario(model);
            return VISTA_FORM;
        }
        try {
            Averia averia = averiaService.comunicar(dto, foto, auth.getName());
            flash.addFlashAttribute("mensaje", "Avería comunicada: la máquina " + averia.getMaquina().getCodigo()
                    + " queda AVERIADA");
            return esOperario(auth) ? "redirect:/averias/mias" : "redirect:/averias/" + averia.getId();
        } catch (AveriaAbiertaException ex) {
            // CU-03, flujo 4a: se avisa y se enlaza a la avería que ya existe
            model.addAttribute("averiaExistenteId", ex.getAveriaId());
            errores.reject("averiaAbierta", ex.getMessage());
        } catch (ReglaNegocioException ex) {
            errores.reject("reglaNegocio", ex.getMessage());
        }
        prepararFormulario(model);
        return VISTA_FORM;
    }

    /** P07. Detalle con su orden de trabajo, si la tiene. */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("averia", averiaService.buscarParaUsuario(id, auth.getName(), veTodas(auth)));
        model.addAttribute("orden", averiaService.ordenDe(id).orElse(null));
        return "averias/detalleAveriaView";
    }

    /** La foto de la avería, con el mismo control de acceso que el detalle. */
    @GetMapping("/{id}/foto")
    public ResponseEntity<Resource> foto(@PathVariable Long id, Authentication auth) {
        Averia averia = averiaService.buscarParaUsuario(id, auth.getName(), veTodas(auth));
        if (averia.getFoto() == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(fotoService.tipo(averia.getFoto()))
                .body(fotoService.cargar(averia.getFoto()));
    }

    /** RN-10: el encargado cierra una avería resuelta. */
    @PostMapping("/{id}/cerrar")
    public String cerrar(@PathVariable Long id, RedirectAttributes flash) {
        try {
            averiaService.cerrar(id);
            flash.addFlashAttribute("mensaje", "Avería cerrada");
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/averias/" + id;
    }

    // ---------------------------------------------------------------- Métodos auxiliares

    private void prepararFormulario(Model model) {
        model.addAttribute("maquinas", maquinaService.listarDisponiblesParaTrabajo());
        model.addAttribute("prioridades", Prioridad.values());
    }

    /** Traduce el filtro de estado del listado al conjunto de estados que se buscan. */
    private Collection<EstadoAveria> estadosDelFiltro(String filtro) {
        if (filtro.equals("TODAS")) {
            return EnumSet.allOf(EstadoAveria.class);
        }
        try {
            return Set.of(EstadoAveria.valueOf(filtro));
        } catch (IllegalArgumentException ex) {
            return EstadoAveria.ABIERTOS; // "ABIERTAS" o cualquier valor desconocido
        }
    }

    private boolean veTodas(Authentication auth) {
        return tieneRol(auth, "ROLE_ADMINISTRADOR") || tieneRol(auth, "ROLE_ENCARGADO");
    }

    private boolean esOperario(Authentication auth) {
        return tieneRol(auth, "ROLE_OPERARIO");
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(rol));
    }
}
