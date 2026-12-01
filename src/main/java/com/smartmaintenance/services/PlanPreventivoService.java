package com.smartmaintenance.services;

import com.smartmaintenance.dto.PlanDTO;
import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.PlanPreventivo;
import com.smartmaintenance.model.Usuario;
import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.model.enums.Rol;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import com.smartmaintenance.repositories.PlanPreventivoRepository;
import com.smartmaintenance.repositories.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Capa de negocio de los planes preventivos (CU-06).
 * Aquí solo se gestionan los planes: las órdenes preventivas las crea el evento diario de MySQL
 * (db/triggers_eventos.sql, RN-12) y, al finalizarlas, OrdenTrabajoService recalcula la próxima revisión (RN-11).
 *
 * Reglas: RN-03 (máquina fuera de servicio), RN-06 (responsable técnico activo) y RN-12 (no desactivar con orden abierta).
 */
@Service
@RequiredArgsConstructor
public class PlanPreventivoService {

    private final PlanPreventivoRepository planPreventivoRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MaquinaService maquinaService;

    // ================================================================ Consultas

    /** Listado P11: activos primero, ordenados por la próxima revisión. */
    @Transactional(readOnly = true)
    public List<PlanPreventivo> listar() {
        return planPreventivoRepository.findAllByOrderByActivoDescProximaRevisionAsc();
    }

    @Transactional(readOnly = true)
    public PlanPreventivo buscarPorId(Long id) {
        return planPreventivoRepository.findConDatosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el plan " + id));
    }

    /** Técnicos que pueden ser responsables de un plan (RN-06). */
    @Transactional(readOnly = true)
    public List<Usuario> tecnicosActivos() {
        return usuarioRepository.findByRolAndActivoTrueOrderByNombreAsc(Rol.TECNICO);
    }

    // ================================================================ Crear, editar y desactivar

    /** Alta de un plan. La máquina no puede estar fuera de servicio (RN-03). */
    @Transactional
    public PlanPreventivo crear(PlanDTO dto) {
        if (dto.getMaquinaId() == null) {
            throw new ReglaNegocioException("Elige la máquina");
        }
        PlanPreventivo plan = new PlanPreventivo();
        plan.setMaquina(maquinaService.buscarDisponibleParaTrabajo(dto.getMaquinaId())); // RN-03
        plan.setActivo(true);
        copiarDatos(dto, plan);
        return planPreventivoRepository.save(plan);
    }

    /**
     * Edición: tareas, periodicidad, responsable y próxima revisión. La máquina no se cambia
     * (si el plan es de otra máquina, se crea un plan nuevo y se desactiva este).
     * Un plan desactivado ya no se edita.
     * Sin save(): JPA guarda los cambios al terminar la transacción (dirty checking).
     */
    @Transactional
    public PlanPreventivo editar(Long id, PlanDTO dto) {
        PlanPreventivo plan = buscarPorId(id);
        if (!plan.isActivo()) {
            throw new ReglaNegocioException("El plan está desactivado y no se puede modificar");
        }
        copiarDatos(dto, plan);
        return plan;
    }

    /** Convierte la entidad en DTO para rellenar el formulario de edición. */
    @Transactional(readOnly = true)
    public PlanDTO aDTO(Long id) {
        PlanPreventivo plan = buscarPorId(id);
        PlanDTO dto = new PlanDTO();
        dto.setMaquinaId(plan.getMaquina().getId());
        dto.setResponsableId(plan.getResponsable() != null ? plan.getResponsable().getId() : null);
        dto.setTareas(plan.getTareas());
        dto.setPeriodicidad(plan.getPeriodicidad());
        dto.setProximaRevision(plan.getProximaRevision());
        return dto;
    }

    /**
     * Baja lógica del plan: deja de generar órdenes, pero se conserva para el historial.
     * No se puede desactivar mientras tenga una orden preventiva sin terminar: primero hay que
     * finalizarla o cancelarla (la misma idea que RN-02 con las máquinas).
     */
    @Transactional
    public void desactivar(Long id) {
        PlanPreventivo plan = buscarPorId(id);
        if (!plan.isActivo()) {
            throw new ReglaNegocioException("El plan ya está desactivado");
        }
        if (ordenTrabajoRepository.existsByPlanIdAndEstadoIn(id, EstadoOrden.ABIERTOS)) {
            throw new ReglaNegocioException("El plan tiene una orden preventiva abierta: finalízala o cancélala antes de desactivarlo");
        }
        plan.setActivo(false);
    }

    // ================================================================ Métodos auxiliares

    /** Copia los campos del formulario en la entidad, aplicando las reglas de cada uno. */
    private void copiarDatos(PlanDTO dto, PlanPreventivo plan) {
        // La fecha no puede ser anterior a hoy, salvo que no se haya tocado
        // (así un plan vencido se puede editar sin obligar a cambiar su fecha).
        LocalDate nueva = dto.getProximaRevision();
        if (!nueva.equals(plan.getProximaRevision()) && nueva.isBefore(LocalDate.now())) {
            throw new ReglaNegocioException("La próxima revisión no puede ser anterior a hoy");
        }
        plan.setProximaRevision(nueva);
        plan.setTareas(dto.getTareas().trim());
        plan.setPeriodicidad(dto.getPeriodicidad());
        plan.setResponsable(dto.getResponsableId() == null ? null : tecnicoActivo(dto.getResponsableId()));
    }

    /** RN-06: el responsable de un plan, como el de una orden, tiene que ser un técnico activo. */
    private Usuario tecnicoActivo(Long id) {
        return usuarioRepository.findById(id)
                .filter(u -> u.getRol() == Rol.TECNICO && u.isActivo())
                .orElseThrow(() -> new ReglaNegocioException("El responsable elegido no es un técnico activo"));
    }
}
