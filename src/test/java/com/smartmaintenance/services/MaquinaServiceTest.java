package com.smartmaintenance.services;

import com.smartmaintenance.dto.MaquinaDTO;
import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.model.PlanPreventivo;
import com.smartmaintenance.model.enums.EstadoMaquina;
import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.repositories.MaquinaRepository;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import com.smartmaintenance.repositories.PlanPreventivoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias de MaquinaService (RN-01, RN-02 y RN-03).
 * Mockito crea un repositorio "falso" (@Mock): no hace falta base de datos,
 * y cada prueba decide qué devuelve el repositorio con when(...).thenReturn(...).
 */
@ExtendWith(MockitoExtension.class)
class MaquinaServiceTest {

    @Mock
    private MaquinaRepository maquinaRepository;

    @Mock
    private OrdenTrabajoRepository ordenTrabajoRepository;

    @Mock
    private PlanPreventivoRepository planPreventivoRepository;

    /** El servicio real, con los tres repositorios falsos inyectados en su constructor. */
    @InjectMocks
    private MaquinaService maquinaService;

    private MaquinaDTO dto(String codigo, String serie) {
        MaquinaDTO dto = new MaquinaDTO();
        dto.setCodigo(codigo);
        dto.setNombre("Prensa hidráulica");
        dto.setNumeroSerie(serie);
        return dto;
    }

    private Maquina maquina(Long id, EstadoMaquina estado) {
        Maquina m = new Maquina();
        m.setId(id);
        m.setCodigo("MAQ-0001");
        m.setEstado(estado);
        return m;
    }

    // ---------------------------------------------------------------- Alta

    @Test
    void crearGuardaLaMaquinaOperativaYConvierteLosCamposVaciosEnNull() {
        when(maquinaRepository.save(any(Maquina.class))).thenAnswer(inv -> inv.getArgument(0));

        Maquina creada = maquinaService.crear(dto("MAQ-0010", "  "));

        assertEquals(EstadoMaquina.OPERATIVA, creada.getEstado());
        assertNull(creada.getNumeroSerie(), "Un número de serie en blanco se guarda como NULL");
        verify(maquinaRepository).save(creada);
    }

    @Test
    void crearConCodigoRepetidoLanzaReglaNegocio() {
        when(maquinaRepository.existsByCodigo("MAQ-0001")).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> maquinaService.crear(dto("MAQ-0001", null)));

        assertTrue(ex.getMessage().contains("MAQ-0001"));
        verify(maquinaRepository, never()).save(any());
    }

    @Test
    void crearConNumeroDeSerieRepetidoLanzaReglaNegocio() {
        when(maquinaRepository.existsByNumeroSerie("HG-150")).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> maquinaService.crear(dto("MAQ-0010", "HG-150")));
        verify(maquinaRepository, never()).save(any());
    }

    // ---------------------------------------------------------------- Edición

    @Test
    void editarPermiteMantenerSuPropioCodigo() {
        Maquina existente = maquina(1L, EstadoMaquina.AVERIADA);
        when(maquinaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(maquinaRepository.existsByCodigoAndIdNot("MAQ-0001", 1L)).thenReturn(false);

        MaquinaDTO cambios = dto("MAQ-0001", null);
        cambios.setUbicacion("Nave 2");
        Maquina editada = maquinaService.editar(1L, cambios);

        assertEquals("Nave 2", editada.getUbicacion());
        assertEquals(EstadoMaquina.AVERIADA, editada.getEstado(), "Editar no cambia el estado");
    }

    @Test
    void editarConElCodigoDeOtraMaquinaLanzaReglaNegocio() {
        when(maquinaRepository.findById(1L)).thenReturn(Optional.of(maquina(1L, EstadoMaquina.OPERATIVA)));
        when(maquinaRepository.existsByCodigoAndIdNot("MAQ-0002", 1L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> maquinaService.editar(1L, dto("MAQ-0002", null)));
    }

    @Test
    void buscarUnaMaquinaQueNoExisteLanzaRecursoNoEncontrado() {
        when(maquinaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> maquinaService.buscarPorId(99L));
    }

    // ---------------------------------------------------------------- Baja (RN-02) y RN-03

    @Test
    void darDeBajaPoneLaMaquinaFueraDeServicio() {
        Maquina m = maquina(1L, EstadoMaquina.OPERATIVA);
        when(maquinaRepository.findById(1L)).thenReturn(Optional.of(m));

        maquinaService.darDeBaja(1L);

        assertEquals(EstadoMaquina.FUERA_DE_SERVICIO, m.getEstado());
        verify(maquinaRepository, never()).delete(any());
    }

    @Test
    void darDeBajaDesactivaLosPlanesPreventivosDeLaMaquina() {
        when(maquinaRepository.findById(1L)).thenReturn(Optional.of(maquina(1L, EstadoMaquina.OPERATIVA)));
        PlanPreventivo plan = new PlanPreventivo();
        when(planPreventivoRepository.findByMaquinaIdAndActivoTrueOrderByProximaRevisionAsc(1L)).thenReturn(List.of(plan));

        maquinaService.darDeBaja(1L);

        assertFalse(plan.isActivo(), "Una máquina fuera de servicio no se revisa");
    }

    @Test
    void noSePuedeDarDeBajaUnaMaquinaConOrdenesAbiertas() {
        Maquina m = maquina(1L, EstadoMaquina.AVERIADA);
        when(maquinaRepository.findById(1L)).thenReturn(Optional.of(m));
        when(ordenTrabajoRepository.countByMaquinaIdAndEstadoIn(1L, EstadoOrden.ABIERTOS)).thenReturn(1L);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> maquinaService.darDeBaja(1L));

        assertTrue(ex.getMessage().contains("1 orden abierta"));
        assertEquals(EstadoMaquina.AVERIADA, m.getEstado(), "El estado no cambia");
    }

    @Test
    void darDeBajaDosVecesLanzaReglaNegocio() {
        when(maquinaRepository.findById(1L)).thenReturn(Optional.of(maquina(1L, EstadoMaquina.FUERA_DE_SERVICIO)));

        assertThrows(ReglaNegocioException.class, () -> maquinaService.darDeBaja(1L));
    }

    @Test
    void unaMaquinaFueraDeServicioNoAdmiteTrabajo() {
        when(maquinaRepository.findById(1L)).thenReturn(Optional.of(maquina(1L, EstadoMaquina.FUERA_DE_SERVICIO)));

        assertThrows(ReglaNegocioException.class, () -> maquinaService.buscarDisponibleParaTrabajo(1L));
    }

    @Test
    void unaMaquinaAveriadaSiAdmiteTrabajo() {
        Maquina m = maquina(1L, EstadoMaquina.AVERIADA);
        when(maquinaRepository.findById(1L)).thenReturn(Optional.of(m));

        assertSame(m, maquinaService.buscarDisponibleParaTrabajo(1L));
    }
}
