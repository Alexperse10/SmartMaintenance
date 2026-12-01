package com.smartmaintenance.services;

import com.smartmaintenance.dto.PlanDTO;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.model.PlanPreventivo;
import com.smartmaintenance.model.Usuario;
import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.model.enums.Periodicidad;
import com.smartmaintenance.model.enums.Rol;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import com.smartmaintenance.repositories.PlanPreventivoRepository;
import com.smartmaintenance.repositories.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias de PlanPreventivoService (CU-06): alta, edición y desactivación de planes,
 * y el cálculo de "vencido" de la entidad (RN-13).
 */
@ExtendWith(MockitoExtension.class)
class PlanPreventivoServiceTest {

    @Mock
    private PlanPreventivoRepository planPreventivoRepository;

    @Mock
    private OrdenTrabajoRepository ordenTrabajoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private MaquinaService maquinaService;

    @InjectMocks
    private PlanPreventivoService planPreventivoService;

    private static final LocalDate HOY = LocalDate.now();

    private PlanDTO dto(LocalDate proxima, Long responsableId) {
        PlanDTO dto = new PlanDTO();
        dto.setMaquinaId(1L);
        dto.setResponsableId(responsableId);
        dto.setTareas("  Engrasar guías y revisar el nivel de aceite  ");
        dto.setPeriodicidad(Periodicidad.MENSUAL);
        dto.setProximaRevision(proxima);
        return dto;
    }

    private PlanPreventivo plan(Long id, LocalDate proxima, boolean activo) {
        PlanPreventivo p = new PlanPreventivo();
        p.setId(id);
        Maquina m = new Maquina();
        m.setId(1L);
        m.setCodigo("MAQ-0001");
        p.setMaquina(m);
        p.setTareas("Tareas antiguas de la revisión");
        p.setPeriodicidad(Periodicidad.SEMANAL);
        p.setProximaRevision(proxima);
        p.setActivo(activo);
        return p;
    }

    private Usuario usuario(Long id, Rol rol, boolean activo) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setRol(rol);
        u.setActivo(activo);
        return u;
    }

    // ---------------------------------------------------------------- Alta

    @Test
    void crearGuardaElPlanActivoConLaMaquinaYElResponsable() {
        Maquina maquina = new Maquina();
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(maquina);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario(5L, Rol.TECNICO, true)));
        when(planPreventivoRepository.save(any(PlanPreventivo.class))).thenAnswer(inv -> inv.getArgument(0));

        PlanPreventivo creado = planPreventivoService.crear(dto(HOY.plusDays(10), 5L));

        assertTrue(creado.isActivo());
        assertSame(maquina, creado.getMaquina());
        assertEquals(5L, creado.getResponsable().getId());
        assertEquals("Engrasar guías y revisar el nivel de aceite", creado.getTareas(), "Se quitan los espacios de los extremos");
        assertNull(creado.getUltimaRevision(), "Un plan nuevo todavía no tiene revisiones");
    }

    @Test
    void crearSinResponsableEsValido() {
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(new Maquina());
        when(planPreventivoRepository.save(any(PlanPreventivo.class))).thenAnswer(inv -> inv.getArgument(0));

        PlanPreventivo creado = planPreventivoService.crear(dto(HOY, null));

        assertNull(creado.getResponsable());
    }

    @Test
    void crearConFechaPasadaLanzaReglaNegocio() {
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(new Maquina());

        assertThrows(ReglaNegocioException.class, () -> planPreventivoService.crear(dto(HOY.minusDays(1), null)));
        verify(planPreventivoRepository, never()).save(any());
    }

    @Test
    void crearConUnaMaquinaFueraDeServicioLanzaReglaNegocio() {
        // RN-03: es MaquinaService quien lanza la excepción; aquí se simula.
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenThrow(new ReglaNegocioException("fuera de servicio"));

        assertThrows(ReglaNegocioException.class, () -> planPreventivoService.crear(dto(HOY, null)));
        verify(planPreventivoRepository, never()).save(any());
    }

    @Test
    void elResponsableTieneQueSerUnTecnicoActivo() {
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(new Maquina());
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario(7L, Rol.OPERARIO, true)));
        when(usuarioRepository.findById(8L)).thenReturn(Optional.of(usuario(8L, Rol.TECNICO, false)));

        assertThrows(ReglaNegocioException.class, () -> planPreventivoService.crear(dto(HOY, 7L)), "Un operario no");
        assertThrows(ReglaNegocioException.class, () -> planPreventivoService.crear(dto(HOY, 8L)), "Un técnico dado de baja no");
    }

    // ---------------------------------------------------------------- Edición

    @Test
    void editarUnPlanVencidoSinCambiarSuFechaEsValido() {
        LocalDate vencida = HOY.minusDays(5);
        PlanPreventivo p = plan(1L, vencida, true);
        when(planPreventivoRepository.findConDatosById(1L)).thenReturn(Optional.of(p));

        planPreventivoService.editar(1L, dto(vencida, null));

        assertEquals(Periodicidad.MENSUAL, p.getPeriodicidad());
        assertEquals(vencida, p.getProximaRevision());
    }

    @Test
    void editarPoniendoUnaFechaPasadaDistintaLanzaReglaNegocio() {
        when(planPreventivoRepository.findConDatosById(1L)).thenReturn(Optional.of(plan(1L, HOY.plusDays(3), true)));

        assertThrows(ReglaNegocioException.class, () -> planPreventivoService.editar(1L, dto(HOY.minusDays(2), null)));
    }

    @Test
    void unPlanDesactivadoNoSeEdita() {
        when(planPreventivoRepository.findConDatosById(1L)).thenReturn(Optional.of(plan(1L, HOY, false)));

        assertThrows(ReglaNegocioException.class, () -> planPreventivoService.editar(1L, dto(HOY, null)));
    }

    // ---------------------------------------------------------------- Desactivar

    @Test
    void desactivarDejaElPlanInactivo() {
        PlanPreventivo p = plan(1L, HOY, true);
        when(planPreventivoRepository.findConDatosById(1L)).thenReturn(Optional.of(p));
        when(ordenTrabajoRepository.existsByPlanIdAndEstadoIn(1L, EstadoOrden.ABIERTOS)).thenReturn(false);

        planPreventivoService.desactivar(1L);

        assertFalse(p.isActivo());
        verify(planPreventivoRepository, never()).delete(any());
    }

    @Test
    void noSeDesactivaUnPlanConUnaOrdenAbierta() {
        PlanPreventivo p = plan(1L, HOY, true);
        when(planPreventivoRepository.findConDatosById(1L)).thenReturn(Optional.of(p));
        when(ordenTrabajoRepository.existsByPlanIdAndEstadoIn(1L, EstadoOrden.ABIERTOS)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> planPreventivoService.desactivar(1L));
        assertTrue(p.isActivo(), "Sigue activo");
    }

    // ---------------------------------------------------------------- RN-13 (método de la entidad)

    @Test
    void unPlanActivoConLaFechaPasadaEstaVencido() {
        PlanPreventivo p = plan(1L, HOY.minusDays(3), true);

        assertTrue(p.isVencido());
        assertEquals(3, p.getDiasRetraso());
    }

    @Test
    void niHoyNiUnPlanInactivoCuentanComoVencidos() {
        assertFalse(plan(1L, HOY, true).isVencido(), "La revisión de hoy aún no está vencida");
        assertFalse(plan(1L, HOY.minusDays(3), false).isVencido(), "Un plan desactivado no se marca");
        assertEquals(0, plan(1L, HOY.plusDays(4), true).getDiasRetraso());
    }
}
