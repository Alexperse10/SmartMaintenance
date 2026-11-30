package com.smartmaintenance.services;

import com.smartmaintenance.dto.MaquinaDTO;
import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.model.OrdenTrabajo;
import com.smartmaintenance.model.enums.EstadoMaquina;
import com.smartmaintenance.repositories.MaquinaRepository;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Capa de negocio de las máquinas: aplica las reglas (RN-01, RN-02) y usa los repositorios.
 * Los controladores nunca llaman directamente a los repositorios.
 */
@Service
@RequiredArgsConstructor
public class MaquinaService {

    private final MaquinaRepository maquinaRepository;
    private final OrdenTrabajoRepository ordenTrabajoRepository;

    @Transactional(readOnly = true)
    public List<Maquina> listar() {
        return maquinaRepository.findAllByOrderByCodigoAsc();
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

    /** Alta de una máquina a partir del DTO del formulario. */
    @Transactional
    public Maquina crear(MaquinaDTO dto) {
        if (maquinaRepository.existsByCodigo(dto.getCodigo())) {
            throw new ReglaNegocioException("Ya existe una máquina con el código " + dto.getCodigo());
        }
        if (dto.getNumeroSerie() != null && !dto.getNumeroSerie().isBlank()
                && maquinaRepository.existsByNumeroSerie(dto.getNumeroSerie())) {
            throw new ReglaNegocioException("Ya existe una máquina con el número de serie " + dto.getNumeroSerie());
        }
        Maquina maquina = new Maquina();
        copiarDatos(dto, maquina);
        maquina.setEstado(EstadoMaquina.OPERATIVA);
        return maquinaRepository.save(maquina);
    }

    /** RN-02: no se borra, se da de baja para conservar el historial. */
    @Transactional
    public void darDeBaja(Long id) {
        Maquina maquina = buscarPorId(id);
        maquina.setEstado(EstadoMaquina.FUERA_DE_SERVICIO);
    }

    private void copiarDatos(MaquinaDTO dto, Maquina maquina) {
        maquina.setCodigo(dto.getCodigo());
        maquina.setNombre(dto.getNombre());
        maquina.setFabricante(dto.getFabricante());
        maquina.setModelo(dto.getModelo());
        maquina.setNumeroSerie(dto.getNumeroSerie() == null || dto.getNumeroSerie().isBlank() ? null : dto.getNumeroSerie());
        maquina.setUbicacion(dto.getUbicacion());
        maquina.setFechaInstalacion(dto.getFechaInstalacion());
        maquina.setDescripcion(dto.getDescripcion());
    }
}
