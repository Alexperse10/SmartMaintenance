package com.smartmaintenance.repositories;

import com.smartmaintenance.model.Averia;
import com.smartmaintenance.model.enums.EstadoAveria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Capa de persistencia de las averías. */
public interface AveriaRepository extends JpaRepository<Averia, Long> {

    /** "Mis averías" del operario (RN-15). */
    List<Averia> findByComunicadaPorEmailOrderByFechaIncidenciaDesc(String email);

    long countByEstado(EstadoAveria estado);
}
