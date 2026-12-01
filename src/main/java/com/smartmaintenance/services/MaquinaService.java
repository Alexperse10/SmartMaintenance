package com.smartmaintenance.services;

import com.smartmaintenance.dto.MaquinaDTO;
import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.model.OrdenTrabajo;
import com.smartmaintenance.model.PlanPreventivo;
import com.smartmaintenance.model.enums.EstadoMaquina;
import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.repositories.MaquinaRepository;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import com.smartmaintenance.repositories.PlanPreventivoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Capa de negocio de las máquinas: aplica las reglas (RN-01, RN-02 y RN-03) y usa los repositorios.
 * Los controladores nunca llaman directamente a los repositorios.
 */
@Service
@RequiredArgsConstructor
public class MaquinaService {

    private final MaquinaRepository maquinaRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;
    private final PlanPreventivoRepository planPreventivoRepository;

    /** Listado completo o, si se indica un estado, solo las máquinas en ese estado. */
    @Transactional(readOnly = true)
    public List<Maquina> listar(EstadoMaquina estado) {
        if (estado == null) {
            return maquinaRepository.findAllByOrderByCodigoAsc();
        }
        return maquinaRepository.findByEstadoOrderByCodigoAsc(estado);
    }

    /** Máquinas que se pueden elegir al comunicar una avería o crear una orden (RN-03). */
    @Transactional(readOnly = true)
    public List<Maquina> listarDisponiblesParaTrabajo() {
        return maquinaRepository.findByEstadoNotOrderByCodigoAsc(EstadoMaquina.FUERA_DE_SERVICIO);
    }

    @Transactional(readOnly = true)
    public Maquina buscarPorId(Long id) {
        return maquinaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la máquina con id " + id));
    }

    /** Historial de la máquina: sus órdenes de trabajo. */
    @Transactional(readOnly = true)
    public List<OrdenTrabajo> historial(Long maquinaId) {
        return ordenTrabajoRepository.findByMaquinaIdOrderByFechaCreacionDesc(maquinaId);
    }

    /** Planes preventivos activos de la máquina (se muestran en su ficha). */
    @Transactional(readOnly = true)
    public List<PlanPreventivo> planes(Long maquinaId) {
        return planPreventivoRepository.findByMaquinaIdAndActivoTrueOrderByProximaRevisionAsc(maquinaId);
    }

    /** Alta de una máquina a partir del DTO del formulario. Siempre empieza OPERATIVA. */
    @Transactional
    public Maquina crear(MaquinaDTO dto) {
        comprobarDuplicados(dto, null);
        Maquina maquina = new Maquina();
        copiarDatos(dto, maquina);
        maquina.setEstado(EstadoMaquina.OPERATIVA);
        return maquinaRepository.save(maquina);
    }

    /**
     * Edición de los datos de una máquina. El estado NO se edita aquí:
     * solo cambia por las reglas (avería, orden finalizada, baja).
     * No hace falta llamar a save(): la entidad está gestionada por JPA dentro de la transacción
     * y, al terminar el método, Hibernate guarda los cambios automáticamente (dirty checking).
     */
    @Transactional
    public Maquina editar(Long id, MaquinaDTO dto) {
        Maquina maquina = buscarPorId(id);
        comprobarDuplicados(dto, id);
        copiarDatos(dto, maquina);
        return maquina;
    }

    /** Convierte la entidad en DTO para rellenar el formulario de edición. */
    @Transactional(readOnly = true)
    public MaquinaDTO aDTO(Long id) {
        Maquina maquina = buscarPorId(id);
        MaquinaDTO dto = new MaquinaDTO();
        dto.setCodigo(maquina.getCodigo());
        dto.setNombre(maquina.getNombre());
        dto.setFabricante(maquina.getFabricante());
        dto.setModelo(maquina.getModelo());
        dto.setNumeroSerie(maquina.getNumeroSerie());
        dto.setUbicacion(maquina.getUbicacion());
        dto.setFechaInstalacion(maquina.getFechaInstalacion());
        dto.setDescripcion(maquina.getDescripcion());
        return dto;
    }

    /**
     * RN-02: no se borra, se da de baja para conservar el historial.
     * Ampliación: no se puede dar de baja mientras tenga órdenes abiertas
     * (sería incoherente una máquina fuera de servicio con un técnico trabajando en ella).
     * Sus planes preventivos se desactivan: una máquina fuera de servicio no se revisa.
     */
    @Transactional
    public void darDeBaja(Long id) {
        Maquina maquina = buscarPorId(id);
        if (maquina.getEstado() == EstadoMaquina.FUERA_DE_SERVICIO) {
            throw new ReglaNegocioException("La máquina " + maquina.getCodigo() + " ya está dada de baja");
        }
        long abiertas = ordenTrabajoRepository.countByMaquinaIdAndEstadoIn(id, EstadoOrden.ABIERTOS);
        if (abiertas > 0) {
            throw new ReglaNegocioException("La máquina " + maquina.getCodigo() + " tiene " + abiertas
                    + (abiertas == 1 ? " orden abierta: finalízala o cancélala" : " órdenes abiertas: finalízalas o cancélalas")
                    + " antes de darla de baja");
        }
        maquina.setEstado(EstadoMaquina.FUERA_DE_SERVICIO);
        planPreventivoRepository.findByMaquinaIdAndActivoTrueOrderByProximaRevisionAsc(id)
                .forEach(plan -> plan.setActivo(false));
    }

    /**
     * RN-03: devuelve la máquina si admite trabajo nuevo (averías u órdenes).
     * La usarán AveriaService y OrdenTrabajoService antes de crear nada.
     */
    @Transactional(readOnly = true)
    public Maquina buscarDisponibleParaTrabajo(Long id) {
        Maquina maquina = buscarPorId(id);
        if (maquina.getEstado() == EstadoMaquina.FUERA_DE_SERVICIO) {
            throw new ReglaNegocioException("La máquina " + maquina.getCodigo()
                    + " está fuera de servicio: no se pueden comunicar averías ni crear órdenes");
        }
        return maquina;
    }

    /**
     * RN-01: código y número de serie únicos.
     * idActual es null en el alta; en la edición es el id de la máquina, que no cuenta como duplicada.
     */
    private void comprobarDuplicados(MaquinaDTO dto, Long idActual) {
        boolean codigoRepetido = idActual == null
                ? maquinaRepository.existsByCodigo(dto.getCodigo())
                : maquinaRepository.existsByCodigoAndIdNot(dto.getCodigo(), idActual);
        if (codigoRepetido) {
            throw new ReglaNegocioException("Ya existe una máquina con el código " + dto.getCodigo());
        }

        String serie = vacioANull(dto.getNumeroSerie());
        if (serie != null) {
            boolean serieRepetida = idActual == null
                    ? maquinaRepository.existsByNumeroSerie(serie)
                    : maquinaRepository.existsByNumeroSerieAndIdNot(serie, idActual);
            if (serieRepetida) {
                throw new ReglaNegocioException("Ya existe una máquina con el número de serie " + serie);
            }
        }
    }

    private void copiarDatos(MaquinaDTO dto, Maquina maquina) {
        maquina.setCodigo(dto.getCodigo());
        maquina.setNombre(dto.getNombre());
        maquina.setFabricante(vacioANull(dto.getFabricante()));
        maquina.setModelo(vacioANull(dto.getModelo()));
        maquina.setNumeroSerie(vacioANull(dto.getNumeroSerie()));
        maquina.setUbicacion(vacioANull(dto.getUbicacion()));
        maquina.setFechaInstalacion(dto.getFechaInstalacion());
        maquina.setDescripcion(vacioANull(dto.getDescripcion()));
    }

    /**
     * Un campo opcional que llega vacío del formulario se guarda como NULL.
     * Importante en numero_serie: es UNIQUE, y dos cadenas vacías "" chocarían; dos NULL no.
     */
    private String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
