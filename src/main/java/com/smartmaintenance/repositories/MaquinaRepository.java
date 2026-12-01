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

    /** Filtro del listado por estado: SELECT ... WHERE estado = ? ORDER BY codigo. */
    List<Maquina> findByEstadoOrderByCodigoAsc(EstadoMaquina estado);

    /** Máquinas que admiten averías y órdenes: todas menos las FUERA_DE_SERVICIO (RN-03). */
    List<Maquina> findByEstadoNotOrderByCodigoAsc(EstadoMaquina estado);

    boolean existsByCodigo(String codigo);

    boolean existsByNumeroSerie(String numeroSerie);

    /**
     * Al editar: ¿hay OTRA máquina (id distinto) con este código?
     * Sin el "IdNot", la propia máquina que se edita contaría como repetida.
     */
    boolean existsByCodigoAndIdNot(String codigo, Long id);

    boolean existsByNumeroSerieAndIdNot(String numeroSerie, Long id);

    long countByEstado(EstadoMaquina estado);
}
