package com.smartmaintenance.services;

import com.smartmaintenance.dto.FinalizarOrdenDTO;
import com.smartmaintenance.dto.OrdenDTO;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.*;
import com.smartmaintenance.model.enums.*;
import com.smartmaintenance.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.Year;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Pruebas unitarias de OrdenTrabajoService: RN-05, RN-06, RN-07, RN-08, RN-10, RN-11, RN-14 y RN-15. */
@ExtendWith(MockitoExtension.class)
class OrdenTrabajoServiceTest {

    private static final String ENCARGADO = "encargado@smartmaintenance.es";
    private static final String TECNICO = "tecnico@smartmaintenance.es";

    @Mock private OrdenTrabajoRepository ordenTrabajoRepository;
    @Mock private CambioEstadoOrdenRepository cambioEstadoOrdenRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private AveriaRepository averiaRepository;
    @Mock private AveriaService averiaService;
    @Mock private MaquinaService maquinaService;
    @Mock private RepuestoRepository repuestoRepository;
    @Mock private RepuestoUsadoRepository repuestoUsadoRepository;

    @InjectMocks
    private OrdenTrabajoService ordenService;

    private Maquina maquina;
    private Usuario encargado;
    private Usuario tecnico;
    private Averia averia;

    @BeforeEach
    void preparar() {
        maquina = new Maquina();
        maquina.setId(1L);
        maquina.setEstado(EstadoMaquina.AVERIADA);

        encargado = usuario(1L, ENCARGADO, Rol.ENCARGADO);
        tecnico = usuario(3L, TECNICO, Rol.TECNICO);

        averia = new Averia();
        averia.setId(7L);
        averia.setMaquina(maquina);
        averia.setEstado(EstadoAveria.PENDIENTE);
    }

    private static Usuario usuario(Long id, String email, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        u.setRol(rol);
        return u;
    }

    private OrdenDTO dto(Long tecnicoId) {
        OrdenDTO dto = new OrdenDTO();
        dto.setPrioridad(Prioridad.ALTA);
        dto.setFechaPrevista(LocalDate.now().plusDays(1));
        dto.setTecnicoId(tecnicoId);
        dto.setDescripcion("  Cambiar los rodamientos del rodillo  ");
        return dto;
    }

    /** Orden guardada en un estado concreto, asignada al técnico de las pruebas. */
    private OrdenTrabajo orden(EstadoOrden estado, TipoMantenimiento tipo) {
        OrdenTrabajo o = new OrdenTrabajo();
        o.setId(20L);
        o.setNumero("OT-2026-0020");
        o.setMaquina(maquina);
        o.setTipo(tipo);
        o.setEstado(estado);
        o.setTecnico(tecnico);
        o.setPrioridad(Prioridad.MEDIA);
        o.setFechaPrevista(LocalDate.now());
        when(ordenTrabajoRepository.findConDatosById(20L)).thenReturn(Optional.of(o));
        return o;
    }

    private FinalizarOrdenDTO finalizarDTO(Boolean revisionCorrecta) {
        FinalizarOrdenDTO dto = new FinalizarOrdenDTO();
        dto.setMinutos(75);
        dto.setObservaciones("Sustituida la resistencia 3");
        dto.setRevisionCorrecta(revisionCorrecta);
        return dto;
    }

    // ---------------------------------------------------------------- Crear

    @Test
    void crearDesdeAveriaConTecnicoQuedaAsignadaConNumeroYDosCambios() {
        int anio = Year.now().getValue();
        when(usuarioRepository.findByEmail(ENCARGADO)).thenReturn(Optional.of(encargado));
        when(averiaService.buscarPorId(7L)).thenReturn(averia);
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(maquina);
        when(ordenTrabajoRepository.ultimoNumero("OT-" + anio + "-____")).thenReturn("OT-" + anio + "-0006");
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(tecnico));
        when(ordenTrabajoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajo creada = ordenService.crear(dto(3L), 7L, ENCARGADO);

        assertEquals("OT-" + anio + "-0007", creada.getNumero());
        assertEquals(TipoMantenimiento.CORRECTIVO, creada.getTipo());
        assertEquals(EstadoOrden.ASIGNADA, creada.getEstado());
        assertEquals("Cambiar los rodamientos del rodillo", creada.getDescripcion());
        assertEquals(2, creada.getCambiosEstado().size(), "RN-08: PENDIENTE y ASIGNADA quedan registrados");
        verify(averiaService).cambiarEstado(averia, EstadoAveria.ASIGNADA);
    }

    @Test
    void crearSinTecnicoQuedaPendienteYElPrimerNumeroDelAnioEs0001() {
        when(usuarioRepository.findByEmail(ENCARGADO)).thenReturn(Optional.of(encargado));
        when(averiaService.buscarPorId(7L)).thenReturn(averia);
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(maquina);
        when(ordenTrabajoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        OrdenTrabajo creada = ordenService.crear(dto(null), 7L, ENCARGADO);

        assertEquals("OT-" + Year.now().getValue() + "-0001", creada.getNumero());
        assertEquals(EstadoOrden.PENDIENTE, creada.getEstado());
        verify(averiaService, never()).cambiarEstado(any(), any());
    }

    @Test
    void unaAveriaQueYaTieneOrdenNoGeneraOtra() {
        when(usuarioRepository.findByEmail(ENCARGADO)).thenReturn(Optional.of(encargado));
        when(averiaService.buscarPorId(7L)).thenReturn(averia);
        when(ordenTrabajoRepository.existsByAveriaId(7L)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> ordenService.crear(dto(3L), 7L, ENCARGADO));
        verify(ordenTrabajoRepository, never()).save(any());
    }

    @Test
    void soloSeAsignaATecnicosActivos() {
        Usuario inactivo = usuario(4L, "tecnico2@smartmaintenance.es", Rol.TECNICO);
        inactivo.setActivo(false);
        when(usuarioRepository.findByEmail(ENCARGADO)).thenReturn(Optional.of(encargado));
        when(averiaService.buscarPorId(7L)).thenReturn(averia);
        when(maquinaService.buscarDisponibleParaTrabajo(1L)).thenReturn(maquina);
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(inactivo));
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(encargado));

        assertThrows(ReglaNegocioException.class, () -> ordenService.crear(dto(4L), 7L, ENCARGADO), "inactivo");
        assertThrows(ReglaNegocioException.class, () -> ordenService.crear(dto(1L), 7L, ENCARGADO), "no es técnico");
    }

    // ---------------------------------------------------------------- Empezar y finalizar

    @Test
    void empezarPoneLaMaquinaEnMantenimientoYLaAveriaEnReparacion() {
        OrdenTrabajo o = orden(EstadoOrden.ASIGNADA, TipoMantenimiento.CORRECTIVO);
        o.setAveria(averia);
        when(usuarioRepository.findByEmail(TECNICO)).thenReturn(Optional.of(tecnico));

        ordenService.empezar(20L, TECNICO);

        assertEquals(EstadoOrden.EN_CURSO, o.getEstado());
        assertEquals(EstadoMaquina.EN_MANTENIMIENTO, maquina.getEstado());
        verify(averiaService).cambiarEstado(averia, EstadoAveria.EN_REPARACION);
        assertEquals(TECNICO, o.getCambiosEstado().getFirst().getUsuario().getEmail());
    }

    @Test
    void unTecnicoNoPuedeTocarLaOrdenDeOtro() {
        orden(EstadoOrden.ASIGNADA, TipoMantenimiento.CORRECTIVO);

        assertThrows(AccessDeniedException.class, () -> ordenService.empezar(20L, "tecnico2@smartmaintenance.es"));
    }

    @Test
    void noSeFinalizaUnaOrdenQueNoEstaEnCurso() {
        orden(EstadoOrden.ASIGNADA, TipoMantenimiento.CORRECTIVO);
        when(usuarioRepository.findByEmail(TECNICO)).thenReturn(Optional.of(tecnico));

        assertThrows(ReglaNegocioException.class, () -> ordenService.finalizar(20L, finalizarDTO(null), TECNICO));
    }

    @Test
    void finalizarCorrectivaResuelveLaAveriaYLaMaquinaVuelveAOperativa() {
        OrdenTrabajo o = orden(EstadoOrden.EN_CURSO, TipoMantenimiento.CORRECTIVO);
        o.setAveria(averia);
        when(usuarioRepository.findByEmail(TECNICO)).thenReturn(Optional.of(tecnico));

        ordenService.finalizar(20L, finalizarDTO(null), TECNICO);

        assertEquals(EstadoOrden.FINALIZADA, o.getEstado());
        assertEquals(75, o.getMinutosEmpleados());
        assertNotNull(o.getFechaFinalizacion());
        verify(averiaService).cambiarEstado(averia, EstadoAveria.RESUELTA);
        assertEquals(EstadoMaquina.OPERATIVA, maquina.getEstado());
    }

    @Test
    void finalizarPreventivaRecalculaLaProximaRevision() {
        OrdenTrabajo o = orden(EstadoOrden.EN_CURSO, TipoMantenimiento.PREVENTIVO);
        PlanPreventivo plan = new PlanPreventivo();
        plan.setPeriodicidad(Periodicidad.MENSUAL);
        o.setPlan(plan);
        when(usuarioRepository.findByEmail(TECNICO)).thenReturn(Optional.of(tecnico));

        ordenService.finalizar(20L, finalizarDTO(true), TECNICO);

        assertEquals(LocalDate.now(), plan.getUltimaRevision());
        assertEquals(LocalDate.now().plusDays(30), plan.getProximaRevision(), "RN-11");
        verify(averiaRepository, never()).save(any());
    }

    @Test
    void preventivaNoSuperadaCreaUnaAveria() {
        orden(EstadoOrden.EN_CURSO, TipoMantenimiento.PREVENTIVO);
        when(usuarioRepository.findByEmail(TECNICO)).thenReturn(Optional.of(tecnico));
        // la primera consulta es antes de crear la avería; la segunda, después
        when(averiaRepository.existsByMaquinaIdAndEstadoIn(eq(1L), any())).thenReturn(false, true);

        ordenService.finalizar(20L, finalizarDTO(false), TECNICO);

        verify(averiaRepository).save(argThat(a -> a.getEstado() == EstadoAveria.PENDIENTE
                && a.getComunicadaPor() == tecnico && a.getDescripcion().contains("no superada")));
        assertEquals(EstadoMaquina.AVERIADA, maquina.getEstado());
    }

    @Test
    void enUnaPreventivaHayQueDecirSiLaRevisionHaSidoCorrecta() {
        orden(EstadoOrden.EN_CURSO, TipoMantenimiento.PREVENTIVO);

        assertThrows(ReglaNegocioException.class, () -> ordenService.finalizar(20L, finalizarDTO(null), TECNICO));
    }

    // ---------------------------------------------------------------- Cancelar

    @Test
    void cancelarUnaCorrectivaCierraLaAveriaYLiberaLaMaquina() {
        OrdenTrabajo o = orden(EstadoOrden.ASIGNADA, TipoMantenimiento.CORRECTIVO);
        o.setAveria(averia);
        when(usuarioRepository.findByEmail(ENCARGADO)).thenReturn(Optional.of(encargado));

        ordenService.cancelar(20L, " Falsa alarma ", ENCARGADO);

        assertEquals(EstadoOrden.CANCELADA, o.getEstado());
        assertEquals("Cancelada: Falsa alarma", o.getObservaciones());
        verify(averiaService).cambiarEstado(averia, EstadoAveria.CERRADA);
        assertEquals(EstadoMaquina.OPERATIVA, maquina.getEstado());
    }

    @Test
    void noSeCancelaUnaOrdenEnCursoNiSinMotivo() {
        orden(EstadoOrden.EN_CURSO, TipoMantenimiento.CORRECTIVO);
        when(usuarioRepository.findByEmail(ENCARGADO)).thenReturn(Optional.of(encargado));

        assertThrows(ReglaNegocioException.class, () -> ordenService.cancelar(20L, "   ", ENCARGADO));
        assertThrows(ReglaNegocioException.class, () -> ordenService.cancelar(20L, "Ya no hace falta", ENCARGADO));
    }

    // ---------------------------------------------------------------- Repuestos usados (CU-15, RN-14)

    /** Repuesto del almacén con un stock y un stock mínimo concretos. */
    private Repuesto repuesto(int stock, int stockMinimo) {
        Repuesto r = new Repuesto();
        r.setId(4L);
        r.setCodigo("REP-0004");
        r.setStock(stock);
        r.setStockMinimo(stockMinimo);
        when(repuestoRepository.findById(4L)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    void registrarRepuestoGuardaElUsoYDejaElDescuentoAlTrigger() {
        OrdenTrabajo o = orden(EstadoOrden.EN_CURSO, TipoMantenimiento.CORRECTIVO);
        Repuesto r = repuesto(6, 2);

        String mensaje = ordenService.registrarRepuesto(20L, 4L, 2, TECNICO);

        verify(repuestoUsadoRepository).save(argThat(u ->
                u.getOrden() == o && u.getRepuesto() == r && u.getCantidad() == 2));
        assertEquals(6, r.getStock(), "Java no descuenta: lo hace trg_descontar_stock");
        assertTrue(mensaje.contains("Quedan 4"));
        assertFalse(mensaje.contains("Stock bajo"));
    }

    @Test
    void siElStockQuedaEnElMinimoSeAvisa() {
        orden(EstadoOrden.EN_CURSO, TipoMantenimiento.CORRECTIVO);
        repuesto(3, 2);

        String mensaje = ordenService.registrarRepuesto(20L, 4L, 1, TECNICO);

        assertTrue(mensaje.contains("Stock bajo"));
    }

    @Test
    void sinStockSuficienteNoSeRegistraYSeDiceCuantosQuedan() {
        orden(EstadoOrden.EN_CURSO, TipoMantenimiento.CORRECTIVO);
        repuesto(1, 1);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> ordenService.registrarRepuesto(20L, 4L, 2, TECNICO));

        assertTrue(ex.getMessage().contains("quedan 1"));
        verify(repuestoUsadoRepository, never()).save(any());
    }

    @Test
    void soloSeApuntanRepuestosEnUnaOrdenEnCursoYConCantidadValida() {
        OrdenTrabajo o = orden(EstadoOrden.ASIGNADA, TipoMantenimiento.CORRECTIVO);
        assertThrows(ReglaNegocioException.class, () -> ordenService.registrarRepuesto(20L, 4L, 1, TECNICO));

        o.setEstado(EstadoOrden.EN_CURSO);
        assertThrows(ReglaNegocioException.class, () -> ordenService.registrarRepuesto(20L, 4L, 0, TECNICO));
        assertThrows(ReglaNegocioException.class, () -> ordenService.registrarRepuesto(20L, null, 1, TECNICO));
        verify(repuestoUsadoRepository, never()).save(any());
    }

    @Test
    void unTecnicoNoApuntaRepuestosEnOrdenesAjenas() {
        orden(EstadoOrden.EN_CURSO, TipoMantenimiento.CORRECTIVO);

        assertThrows(AccessDeniedException.class,
                () -> ordenService.registrarRepuesto(20L, 4L, 1, "otro.tecnico@smartmaintenance.es"));
    }
}
