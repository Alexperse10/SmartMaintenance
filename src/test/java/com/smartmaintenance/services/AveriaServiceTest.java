package com.smartmaintenance.services;

import com.smartmaintenance.dto.AveriaDTO;
import com.smartmaintenance.exceptions.AveriaAbiertaException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Averia;
import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.model.Usuario;
import com.smartmaintenance.model.enums.EstadoAveria;
import com.smartmaintenance.model.enums.EstadoMaquina;
import com.smartmaintenance.model.enums.Prioridad;
import com.smartmaintenance.repositories.AveriaRepository;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import com.smartmaintenance.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Pruebas unitarias de AveriaService: RN-03, RN-04, RN-05, RN-10 y RN-15. */
@ExtendWith(MockitoExtension.class)
class AveriaServiceTest {

    @Mock private AveriaRepository averiaRepository;
    @Mock private OrdenTrabajoRepository ordenTrabajoRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private MaquinaService maquinaService;
    @Mock private FotoService fotoService;

    @InjectMocks
    private AveriaService averiaService;

    private Maquina maquina;
    private Usuario operario;

    @BeforeEach
    void preparar() {
        maquina = new Maquina();
        maquina.setId(1L);
        maquina.setCodigo("MAQ-0001");
        maquina.setEstado(EstadoMaquina.OPERATIVA);

        operario = new Usuario();
        operario.setEmail("operario@smartmaintenance.es");
    }

    private AveriaDTO dto() {
        AveriaDTO dto = new AveriaDTO();
        dto.setMaquinaId(1L);
        dto.setPrioridad(Prioridad.ALTA);
        dto.setDescripcion("  Fuga de aceite en el cilindro  ");
        return dto;
    }

    private Averia averia(EstadoAveria estado) {
        Averia a = new Averia();
        a.setId(5L);
        a.setEstado(estado);
        a.setComunicadaPor(operario);
        return a;
    }

    // ---------------------------------------------------------------- Comunicar (CU-03)

    @Test
    void comunicarDejaLaAveriaPendienteYLaMaquinaAveriada() {
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(maquina);
        when(averiaRepository.findFirstByMaquinaIdAndEstadoIn(1L, EstadoAveria.ABIERTOS)).thenReturn(Optional.empty());
        when(usuarioRepository.findByEmail(operario.getEmail())).thenReturn(Optional.of(operario));
        when(averiaRepository.save(any(Averia.class))).thenAnswer(inv -> inv.getArgument(0));

        Averia averia = averiaService.comunicar(dto(), null, operario.getEmail());

        assertEquals(EstadoAveria.PENDIENTE, averia.getEstado());
        assertEquals(EstadoMaquina.AVERIADA, maquina.getEstado());
        assertSame(operario, averia.getComunicadaPor());
        assertEquals("Fuga de aceite en el cilindro", averia.getDescripcion(), "Se quitan los espacios de los extremos");
        assertNotNull(averia.getFechaIncidencia());
        verifyNoInteractions(fotoService);
    }

    @Test
    void siYaHayUnaAveriaAbiertaSeAvisaConSuId() {
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(maquina);
        when(averiaRepository.findFirstByMaquinaIdAndEstadoIn(1L, EstadoAveria.ABIERTOS))
                .thenReturn(Optional.of(averia(EstadoAveria.ASIGNADA)));

        AveriaAbiertaException ex = assertThrows(AveriaAbiertaException.class,
                () -> averiaService.comunicar(dto(), null, operario.getEmail()));

        assertEquals(5L, ex.getAveriaId());
        assertEquals(EstadoMaquina.OPERATIVA, maquina.getEstado(), "La máquina no cambia");
        verify(averiaRepository, never()).save(any());
    }

    @Test
    void unaMaquinaFueraDeServicioNoAdmiteAverias() {
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenThrow(new ReglaNegocioException("fuera de servicio"));

        assertThrows(ReglaNegocioException.class, () -> averiaService.comunicar(dto(), null, operario.getEmail()));
        verify(averiaRepository, never()).save(any());
    }

    // ---------------------------------------------------------------- Ver (RN-15)

    @Test
    void unOperarioNoPuedeVerLaAveriaDeOtro() {
        when(averiaRepository.findConDatosById(5L)).thenReturn(Optional.of(averia(EstadoAveria.PENDIENTE)));

        assertThrows(AccessDeniedException.class,
                () -> averiaService.buscarParaUsuario(5L, "otro@smartmaintenance.es", false));
    }

    @Test
    void elEncargadoVeTodasYElOperarioLasSuyas() {
        when(averiaRepository.findConDatosById(5L)).thenReturn(Optional.of(averia(EstadoAveria.PENDIENTE)));

        assertNotNull(averiaService.buscarParaUsuario(5L, "encargado@smartmaintenance.es", true));
        assertNotNull(averiaService.buscarParaUsuario(5L, operario.getEmail(), false));
    }

    // ---------------------------------------------------------------- Cerrar (RN-10)

    @Test
    void cerrarUnaAveriaResuelta() {
        Averia a = averia(EstadoAveria.RESUELTA);
        when(averiaRepository.findConDatosById(5L)).thenReturn(Optional.of(a));

        averiaService.cerrar(5L);

        assertEquals(EstadoAveria.CERRADA, a.getEstado());
    }

    @Test
    void noSePuedeCerrarUnaAveriaSinResolver() {
        Averia a = averia(EstadoAveria.EN_REPARACION);
        when(averiaRepository.findConDatosById(5L)).thenReturn(Optional.of(a));

        assertThrows(ReglaNegocioException.class, () -> averiaService.cerrar(5L));
        assertEquals(EstadoAveria.EN_REPARACION, a.getEstado());
    }
}
