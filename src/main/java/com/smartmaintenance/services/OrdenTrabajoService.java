package com.smartmaintenance.services;

import com.smartmaintenance.dto.FinalizarOrdenDTO;
import com.smartmaintenance.dto.OrdenDTO;
import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.*;
import com.smartmaintenance.model.enums.*;
import com.smartmaintenance.repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Capa de negocio de las órdenes de trabajo: el núcleo de la aplicación.
 * Cada operación cambia el estado de la orden y, en cadena, el de la máquina, la avería o el plan.
 * Todo ocurre dentro de una transacción (@Transactional): o se guardan todos los cambios o ninguno.
 *
 * Reglas: RN-05, RN-06, RN-07 (transiciones), RN-08 (historial), RN-09, RN-10, RN-11, RN-14 (repuestos) y RN-15.
 */
@Service
@RequiredArgsConstructor
public class OrdenTrabajoService {

    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final CambioEstadoOrdenRepository cambioEstadoOrdenRepository;
    private final UsuarioRepository usuarioRepository;
    private final AveriaRepository averiaRepository;
    private final AveriaService averiaService;
    private final MaquinaService maquinaService;
    private final RepuestoRepository repuestoRepository;
    private final RepuestoUsadoRepository repuestoUsadoRepository;

    // ================================================================ Consultas

    @Transactional(readOnly = true)
    public List<OrdenTrabajo> buscar(Collection<EstadoOrden> estados, TipoMantenimiento tipo, Long tecnicoId) {
        return ordenTrabajoRepository.buscar(estados, tipo, tecnicoId);
    }

    /** "Mis órdenes" (P16): las abiertas o, si se pide, las ya terminadas. */
    @Transactional(readOnly = true)
    public List<OrdenTrabajo> misOrdenes(String email, boolean terminadas) {
        Set<EstadoOrden> estados = terminadas
                ? EnumSet.of(EstadoOrden.FINALIZADA, EstadoOrden.CANCELADA)
                : EnumSet.of(EstadoOrden.ASIGNADA, EstadoOrden.EN_CURSO);
        return ordenTrabajoRepository.findByTecnicoEmailAndEstadoInOrderByFechaPrevistaAsc(email, estados);
    }

    @Transactional(readOnly = true)
    public OrdenTrabajo buscarPorId(Long id) {
        return ordenTrabajoRepository.findConDatosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la orden " + id));
    }

    /** RN-15: el administrador y el encargado ven todas; el técnico, solo las suyas. */
    @Transactional(readOnly = true)
    public OrdenTrabajo buscarParaUsuario(Long id, String email, boolean veTodas) {
        OrdenTrabajo orden = buscarPorId(id);
        if (!veTodas) {
            comprobarQueEsSuya(orden, email);
        }
        return orden;
    }

    /** Historial de estados de la orden (RN-08). */
    @Transactional(readOnly = true)
    public List<CambioEstadoOrden> historial(Long ordenId) {
        return cambioEstadoOrdenRepository.findByOrdenIdOrderByFechaAsc(ordenId);
    }

    /** Repuestos consumidos en la orden (P10). */
    @Transactional(readOnly = true)
    public List<RepuestoUsado> repuestosUsados(Long ordenId) {
        return repuestoUsadoRepository.findByOrdenId(ordenId);
    }

    /** Repuestos que se pueden añadir a una orden: los que tienen alguna unidad en el almacén. */
    @Transactional(readOnly = true)
    public List<Repuesto> repuestosConStock() {
        return repuestoRepository.findByStockGreaterThanOrderByCodigoAsc(0);
    }

    /** Técnicos que se pueden asignar (RN-06). */
    @Transactional(readOnly = true)
    public List<Usuario> tecnicosActivos() {
        return usuarioRepository.findByRolAndActivoTrueOrderByNombreAsc(Rol.TECNICO);
    }

    // ================================================================ Crear y asignar (encargado)

    /** RN-05: una avería genera como máximo una orden, y solo mientras está PENDIENTE. */
    @Transactional(readOnly = true)
    public Averia averiaParaNuevaOrden(Long averiaId) {
        Averia averia = averiaService.buscarPorId(averiaId);
        if (averia.getEstado() != EstadoAveria.PENDIENTE || ordenTrabajoRepository.existsByAveriaId(averiaId)) {
            throw new ReglaNegocioException("La avería " + averiaId + " ya tiene orden de trabajo o no está pendiente");
        }
        return averia;
    }

    /**
     * CU-05. Crear una orden correctiva, desde una avería (averiaId) o directamente sobre una máquina.
     * Sin técnico queda PENDIENTE; con técnico, ASIGNADA.
     */
    @Transactional
    public OrdenTrabajo crear(OrdenDTO dto, Long averiaId, String email) {
        Usuario usuario = usuarioPorEmail(email);
        OrdenTrabajo orden = new OrdenTrabajo();

        if (averiaId != null) {
            Averia averia = averiaParaNuevaOrden(averiaId);
            orden.setAveria(averia);
            orden.setMaquina(maquinaService.buscarDisponibleParaTrabajo(averia.getMaquina().getId())); // RN-03
        } else {
            if (dto.getMaquinaId() == null) {
                throw new ReglaNegocioException("Elige la máquina");
            }
            orden.setMaquina(maquinaService.buscarDisponibleParaTrabajo(dto.getMaquinaId()));        // RN-03
        }

        orden.setNumero(siguienteNumero());
        orden.setTipo(TipoMantenimiento.CORRECTIVO);
        orden.setDescripcion(dto.getDescripcion().trim());
        orden.setPrioridad(dto.getPrioridad());
        orden.setFechaPrevista(dto.getFechaPrevista());
        orden.setFechaCreacion(LocalDateTime.now());
        orden.setEstado(EstadoOrden.PENDIENTE);
        registrarCambio(orden, null, EstadoOrden.PENDIENTE, usuario);

        if (dto.getTecnicoId() != null) {
            asignarTecnico(orden, dto.getTecnicoId(), usuario);
        }
        return ordenTrabajoRepository.save(orden); // los cambios de estado se guardan en cascada
    }

    /**
     * Asignar (o cambiar) el técnico de una orden PENDIENTE o ASIGNADA.
     * Sirve también para las preventivas que el evento crea sin responsable.
     */
    @Transactional
    public void asignar(Long id, Long tecnicoId, LocalDate fechaPrevista, String email) {
        OrdenTrabajo orden = buscarPorId(id);
        if (orden.getEstado() != EstadoOrden.PENDIENTE && orden.getEstado() != EstadoOrden.ASIGNADA) {
            throw new ReglaNegocioException("Solo se puede asignar una orden PENDIENTE o ASIGNADA");
        }
        if (tecnicoId == null) {
            throw new ReglaNegocioException("Elige un técnico");
        }
        if (fechaPrevista != null) {
            if (fechaPrevista.isBefore(LocalDate.now())) {
                throw new ReglaNegocioException("La fecha prevista no puede ser anterior a hoy");
            }
            orden.setFechaPrevista(fechaPrevista);
        }
        asignarTecnico(orden, tecnicoId, usuarioPorEmail(email));
    }

    // ================================================================ Ejecutar (técnico)

    /** CU-10, paso 1. La orden pasa a EN_CURSO, la máquina a EN_MANTENIMIENTO y la avería a EN_REPARACION. */
    @Transactional
    public void empezar(Long id, String email) {
        OrdenTrabajo orden = buscarPorId(id);
        comprobarQueEsSuya(orden, email);
        cambiarEstado(orden, EstadoOrden.EN_CURSO, usuarioPorEmail(email));

        orden.getMaquina().setEstado(EstadoMaquina.EN_MANTENIMIENTO);
        if (orden.getAveria() != null) {
            averiaService.cambiarEstado(orden.getAveria(), EstadoAveria.EN_REPARACION);
        }
    }

    /**
     * CU-10, paso 4. Finalizar la orden (RN-09, RN-10 y RN-11).
     *  - Correctiva: la avería pasa a RESUELTA (el encargado la cerrará).
     *  - Preventiva: el plan recalcula su próxima revisión. Si la revisión NO ha sido correcta,
     *    se crea una avería para el encargado y la máquina queda AVERIADA (flujo 4a).
     *  - La máquina vuelve a OPERATIVA, salvo que le quede alguna avería abierta.
     */
    @Transactional
    public void finalizar(Long id, FinalizarOrdenDTO dto, String email) {
        OrdenTrabajo orden = buscarPorId(id);
        comprobarQueEsSuya(orden, email);
        boolean preventiva = orden.getTipo() == TipoMantenimiento.PREVENTIVO;
        if (preventiva && dto.getRevisionCorrecta() == null) {
            throw new ReglaNegocioException("Indica si la revisión ha sido correcta");
        }
        Usuario tecnico = usuarioPorEmail(email);
        cambiarEstado(orden, EstadoOrden.FINALIZADA, tecnico);

        orden.setMinutosEmpleados(dto.getMinutos());
        orden.setObservaciones(dto.getObservaciones().trim());
        orden.setFechaFinalizacion(LocalDateTime.now());

        if (orden.getAveria() != null) {
            averiaService.cambiarEstado(orden.getAveria(), EstadoAveria.RESUELTA);
        }
        if (preventiva) {
            orden.setRevisionCorrecta(dto.getRevisionCorrecta());
            if (orden.getPlan() != null) {
                PlanPreventivo plan = orden.getPlan();
                plan.setUltimaRevision(LocalDate.now());
                plan.setProximaRevision(LocalDate.now().plusDays(plan.getPeriodicidad().getDias())); // RN-11
            }
            if (!dto.getRevisionCorrecta()) {
                crearAveriaPorRevisionIncorrecta(orden, tecnico);
            }
        }
        actualizarEstadoMaquina(orden.getMaquina());
    }

    /**
     * CU-15. Registrar un repuesto usado en una orden EN_CURSO del propio técnico (RN-14 y RN-15).
     * Aquí solo se comprueba que hay stock suficiente; al guardar la fila, el trigger
     * trg_descontar_stock de MySQL resta la cantidad del stock. Por eso Java no toca repuesto.stock:
     * si lo restara también, el stock se descontaría dos veces.
     *
     * @return el mensaje para el técnico, con el aviso de stock bajo si queda en el mínimo o por debajo
     */
    @Transactional
    public String registrarRepuesto(Long ordenId, Long repuestoId, Integer cantidad, String email) {
        OrdenTrabajo orden = buscarPorId(ordenId);
        comprobarQueEsSuya(orden, email);
        if (orden.getEstado() != EstadoOrden.EN_CURSO) {
            throw new ReglaNegocioException("Los repuestos se apuntan mientras la orden está EN CURSO");
        }
        if (repuestoId == null) {
            throw new ReglaNegocioException("Elige el repuesto");
        }
        if (cantidad == null || cantidad < 1) {
            throw new ReglaNegocioException("La cantidad debe ser al menos 1");
        }
        Repuesto repuesto = repuestoRepository.findById(repuestoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el repuesto " + repuestoId));
        if (cantidad > repuesto.getStock()) {                                   // RN-14, flujo 3a
            throw new ReglaNegocioException("No hay stock suficiente de " + repuesto.getCodigo()
                    + ": quedan " + repuesto.getStock() + " unidades");
        }

        RepuestoUsado uso = new RepuestoUsado();
        uso.setOrden(orden);
        uso.setRepuesto(repuesto);
        uso.setCantidad(cantidad);
        repuestoUsadoRepository.save(uso); // al insertar, el trigger hace: stock = stock - cantidad

        int quedan = repuesto.getStock() - cantidad;
        String mensaje = "Añadido " + cantidad + " × " + repuesto.getCodigo() + ". Quedan " + quedan + " en el almacén";
        if (quedan <= repuesto.getStockMinimo()) {                              // RN-14: aviso de stock bajo
            mensaje += ". ¡Stock bajo! (mínimo " + repuesto.getStockMinimo() + "): avisa para que se pidan más";
        }
        return mensaje;
    }

    // ================================================================ Cancelar (encargado)

    /**
     * Cancelar una orden PENDIENTE o ASIGNADA (RN-07). El motivo es obligatorio.
     *  - Correctiva: su avería se CIERRA («no procede») y la máquina deja de estar AVERIADA si no le quedan averías.
     *  - Preventiva: se salta esa revisión; la siguiente se calcula desde la fecha prevista.
     */
    @Transactional
    public void cancelar(Long id, String motivo, String email) {
        if (motivo == null || motivo.isBlank()) {
            throw new ReglaNegocioException("Escribe el motivo de la cancelación");
        }
        OrdenTrabajo orden = buscarPorId(id);
        cambiarEstado(orden, EstadoOrden.CANCELADA, usuarioPorEmail(email));
        orden.setObservaciones("Cancelada: " + motivo.trim());

        if (orden.getAveria() != null) {
            averiaService.cambiarEstado(orden.getAveria(), EstadoAveria.CERRADA);
            if (orden.getMaquina().getEstado() == EstadoMaquina.AVERIADA) {
                actualizarEstadoMaquina(orden.getMaquina());
            }
        }
        if (orden.getPlan() != null) {
            PlanPreventivo plan = orden.getPlan();
            LocalDate desde = orden.getFechaPrevista() != null ? orden.getFechaPrevista() : LocalDate.now();
            plan.setProximaRevision(desde.plusDays(plan.getPeriodicidad().getDias()));
        }
    }

    // ================================================================ Métodos auxiliares

    /** RN-07 + RN-08: comprueba la transición, cambia el estado y deja constancia de quién y cuándo. */
    void cambiarEstado(OrdenTrabajo orden, EstadoOrden nuevo, Usuario usuario) {
        comprobarTransicion(orden, nuevo);
        EstadoOrden anterior = orden.getEstado();
        orden.setEstado(nuevo);
        registrarCambio(orden, anterior, nuevo, usuario);
    }

    /** RN-07: comprueba que el cambio de estado está permitido antes de hacerlo. */
    void comprobarTransicion(OrdenTrabajo orden, EstadoOrden nuevo) {
        if (!orden.getEstado().puedePasarA(nuevo)) {
            throw new ReglaNegocioException("Una orden " + orden.getEstado() + " no puede pasar a " + nuevo);
        }
    }

    private void registrarCambio(OrdenTrabajo orden, EstadoOrden anterior, EstadoOrden nuevo, Usuario usuario) {
        CambioEstadoOrden cambio = new CambioEstadoOrden();
        cambio.setOrden(orden);
        cambio.setUsuario(usuario);
        cambio.setEstadoAnterior(anterior);
        cambio.setEstadoNuevo(nuevo);
        cambio.setFecha(LocalDateTime.now());
        orden.getCambiosEstado().add(cambio); // composición: se guarda en cascada con la orden
    }

    /** RN-06: solo técnicos activos. Si la orden estaba PENDIENTE pasa a ASIGNADA (y su avería también). */
    private void asignarTecnico(OrdenTrabajo orden, Long tecnicoId, Usuario quienAsigna) {
        Usuario tecnico = usuarioRepository.findById(tecnicoId)
                .filter(u -> u.getRol() == Rol.TECNICO && u.isActivo())
                .orElseThrow(() -> new ReglaNegocioException("El usuario elegido no es un técnico activo"));
        orden.setTecnico(tecnico);
        if (orden.getEstado() == EstadoOrden.PENDIENTE) {
            cambiarEstado(orden, EstadoOrden.ASIGNADA, quienAsigna);
            if (orden.getAveria() != null) {
                averiaService.cambiarEstado(orden.getAveria(), EstadoAveria.ASIGNADA);
            }
        }
    }

    /** RN-15: un técnico solo trabaja con sus órdenes. Spring Security convierte la excepción en un 403. */
    private void comprobarQueEsSuya(OrdenTrabajo orden, String email) {
        if (orden.getTecnico() == null || !orden.getTecnico().getEmail().equals(email)) {
            throw new AccessDeniedException("La orden " + orden.getNumero() + " no es tuya");
        }
    }

    /**
     * RN-10: tras terminar el trabajo, la máquina queda OPERATIVA o, si aún tiene alguna avería abierta, AVERIADA.
     * (El trigger trg_orden_finalizada aplica la misma regla en la base de datos.)
     */
    private void actualizarEstadoMaquina(Maquina maquina) {
        boolean tieneAveriasAbiertas = averiaRepository.existsByMaquinaIdAndEstadoIn(maquina.getId(), EstadoAveria.ABIERTOS);
        maquina.setEstado(tieneAveriasAbiertas ? EstadoMaquina.AVERIADA : EstadoMaquina.OPERATIVA);
    }

    /** CU-10, flujo 4a: la revisión preventiva no ha ido bien, así que se avisa con una avería. */
    private void crearAveriaPorRevisionIncorrecta(OrdenTrabajo orden, Usuario tecnico) {
        if (averiaRepository.existsByMaquinaIdAndEstadoIn(orden.getMaquina().getId(), EstadoAveria.ABIERTOS)) {
            return; // RN-05: ya tiene una avería abierta, no se crea otra
        }
        Averia averia = new Averia();
        averia.setMaquina(orden.getMaquina());
        averia.setComunicadaPor(tecnico);
        averia.setDescripcion("Revisión preventiva " + orden.getNumero() + " no superada: " + orden.getObservaciones());
        averia.setPrioridad(orden.getPrioridad());
        averia.setFechaIncidencia(LocalDateTime.now());
        averia.setEstado(EstadoAveria.PENDIENTE);
        averiaRepository.save(averia);
    }

    /** Número OT-AAAA-NNNN: el último del año + 1 (OT-2026-0006 -> OT-2026-0007). */
    private String siguienteNumero() {
        String prefijo = "OT-" + Year.now().getValue() + "-";
        String ultimo = ordenTrabajoRepository.ultimoNumero(prefijo + "____");
        int siguiente = ultimo == null ? 1 : Integer.parseInt(ultimo.substring(prefijo.length())) + 1;
        return prefijo + String.format("%04d", siguiente);
    }

    private Usuario usuarioPorEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + email));
    }
}
