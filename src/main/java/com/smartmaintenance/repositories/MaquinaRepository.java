package com.smartmaintenance.repositories;

import com.smartmaintenance.model.Maquina;
import com.smartmaintenance.model.enums.EstadoMaquina;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Capa de persistencia de las máquinas.
 * Spring Data JPA genera la consulta SQL a partir del nombre de cada método.
 */
public interface MaquinaRepository extends JpaRepository<Maquina, Long> {

    List<Maquina> findAllByOrderByCodigoAsc();

    boolean existsByCodigo(String codigo);

    boolean existsByNumeroSerie(String numeroSerie);

    long countByEstado(EstadoMaquina estado);
}
