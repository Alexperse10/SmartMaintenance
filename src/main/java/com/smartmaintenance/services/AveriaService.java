package com.smartmaintenance.services;

import com.smartmaintenance.model.Averia;
import com.smartmaintenance.repositories.AveriaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Capa de negocio de las averías (diciembre - enero).
 * Por implementar:
 *  - comunicar(dto, email): RN-03, RN-04 y RN-05 (una avería abierta por máquina; la máquina pasa a AVERIADA).
 *  - cerrar(id): RESUELTA -> CERRADA (la revisa el encargado).
 */
@Service
@RequiredArgsConstructor
public class AveriaService {

    private final AveriaRepository averiaRepository;

    @Transactional(readOnly = true)
    public List<Averia> misAverias(String email) {
        return averiaRepository.findByComunicadaPorEmailOrderByFechaIncidenciaDesc(email);
    }
}
