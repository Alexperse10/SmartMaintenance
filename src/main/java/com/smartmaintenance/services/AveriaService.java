package com.smartmaintenance.services;

import com.smartmaintenance.dto.AveriaDTO;
import com.smartmaintenance.exceptions.AveriaAbiertaException;
import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Averia;
import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.model.OrdenTrabajo;
import com.smartmaintenance.model.Usuario;
import com.smartmaintenance.model.enums.EstadoAveria;
import com.smartmaintenance.model.enums.EstadoMaquina;
import com.smartmaintenance.model.enums.Prioridad;
import com.smartmaintenance.repositories.AveriaRepository;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import com.smartmaintenance.repositories.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Capa de negocio de las averías (el AVISO de un problema; el trabajo va en su orden de trabajo).
 * Reglas: RN-03, RN-04, RN-05, RN-10 (cerrar) y RN-15 (el operario solo ve las suyas).
 */
@Service
@RequiredArgsConstructor
public class AveriaService {

    private final AveriaRepository averiaRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MaquinaService maquinaService;
    private final FotoService fotoService;

    /** Listado del encargado con filtros (null = sin filtrar). */
    @Transactional(readOnly = true)
    public List<Averia> buscar(Collection<EstadoAveria> estados, Prioridad prioridad, Long maquinaId) {
        return averiaRepository.buscar(estados, prioridad, maquinaId);
    }

    @Transactional(readOnly = true)
    public List<Averia> misAverias(String email) {
        return averiaRepository.findByComunicadaPorEmailOrderByFechaIncidenciaDesc(email);
    }

    @Transactional(readOnly = true)
    public Averia buscarPorId(Long id) {
        return averiaRepository.findConDatosById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la avería " + id));
    }

    /**
     * RN-15: el administrador y el encargado ven todas; el resto, solo las que han comunicado.
     * AccessDeniedException la recoge Spring Security y muestra la página 403.
     */
    @Transactional(readOnly = true)
    public Averia buscarParaUsuario(Long id, String email, boolean veTodas) {
        Averia averia = buscarPorId(id);
        if (!veTodas && !averia.getComunicadaPor().getEmail().equals(email)) {
            throw new AccessDeniedException("La avería " + id + " no es tuya");
        }
        return averia;
    }

    /** La orden correctiva de la avería, si ya se ha creado. */
    @Transactional(readOnly = true)
    public Optional<OrdenTrabajo> ordenDe(Long averiaId) {
        return ordenTrabajoRepository.findByAveriaId(averiaId);
    }

    /**
     * CU-03. Comunicar una avería.
     * Todo pasa dentro de una transacción: si algo falla, no se guarda nada a medias.
     */
    @Transactional
    public Averia comunicar(AveriaDTO dto, MultipartFile foto, String email) {
        // RN-03: la máquina existe y no está fuera de servicio
        Maquina maquina = maquinaService.buscarDisponibleParaTrabajo(dto.getMaquinaId());

        // RN-05: como mucho una avería abierta por máquina
        averiaRepository.findFirstByMaquinaIdAndEstadoIn(maquina.getId(), EstadoAveria.ABIERTOS)
                .ifPresent(abierta -> {
                    throw new AveriaAbiertaException("La máquina " + maquina.getCodigo()
                            + " ya tiene una avería abierta (nº " + abierta.getId() + ")", abierta.getId());
                });

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + email));

        Averia averia = new Averia();
        averia.setMaquina(maquina);
        averia.setComunicadaPor(usuario);
        averia.setDescripcion(dto.getDescripcion().trim());
        averia.setPrioridad(dto.getPrioridad());
        averia.setFechaIncidencia(LocalDateTime.now());
        averia.setEstado(EstadoAveria.PENDIENTE);              // RN-04
        if (foto != null && !foto.isEmpty()) {
            averia.setFoto(fotoService.guardar(foto));         // CU-03, flujo 3b
        }

        maquina.setEstado(EstadoMaquina.AVERIADA);             // RN-04 (JPA lo guarda al terminar)
        return averiaRepository.save(averia);
    }

    /** RN-10: el encargado revisa una avería RESUELTA y la da por cerrada. */
    @Transactional
    public void cerrar(Long id) {
        Averia averia = buscarPorId(id);
        if (averia.getEstado() != EstadoAveria.RESUELTA) {
            throw new ReglaNegocioException("Solo se puede cerrar una avería RESUELTA (con su orden de trabajo finalizada)");
        }
        cambiarEstado(averia, EstadoAveria.CERRADA);
    }

    /**
     * Único punto donde cambia el estado de una avería: comprueba que la transición está permitida.
     * Lo usará también OrdenTrabajoService (asignar, empezar y finalizar la orden).
     */
    public void cambiarEstado(Averia averia, EstadoAveria nuevo) {
        if (!averia.getEstado().puedePasarA(nuevo)) {
            throw new ReglaNegocioException("Una avería " + averia.getEstado() + " no puede pasar a " + nuevo);
        }
        averia.setEstado(nuevo);
    }
}
