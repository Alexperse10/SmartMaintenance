package com.smartmaintenance.repositories;

import com.smartmaintenance.model.Averia;
import com.smartmaintenance.model.enums.EstadoAveria;
import com.smartmaintenance.model.enums.Prioridad;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Capa de persistencia de las averías.
 * Como spring.jpa.open-in-view=false, las vistas no pueden cargar relaciones LAZY por su cuenta:
 * por eso las consultas que van a una vista usan @EntityGraph para traer la máquina y el usuario
 * en la misma SELECT (con un JOIN), en vez de una consulta extra por cada fila.
 */
public interface AveriaRepository extends JpaRepository<Averia, Long> {

    /**
     * Listado del encargado con filtros (P06). Un filtro a null significa "todos":
     * por eso cada condición es "(:param IS NULL OR ...)".
     */
    @EntityGraph(attributePaths = {"maquina", "comunicadaPor"})
    @Query("""
            SELECT a FROM Averia a
            WHERE a.estado IN :estados
              AND (:prioridad IS NULL OR a.prioridad = :prioridad)
              AND (:maquinaId IS NULL OR a.maquina.id = :maquinaId)
            ORDER BY a.fechaIncidencia DESC
            """)
    List<Averia> buscar(@Param("estados") Collection<EstadoAveria> estados,
                        @Param("prioridad") Prioridad prioridad,
                        @Param("maquinaId") Long maquinaId);

    /** "Mis averías" del operario (RN-15). */
    @EntityGraph(attributePaths = "maquina")
    List<Averia> findByComunicadaPorEmailOrderByFechaIncidenciaDesc(String email);

    /** Detalle (P07). "ConDatos" no cambia la consulta: Spring Data ignora lo que hay entre "find" y "By". */
    @EntityGraph(attributePaths = {"maquina", "comunicadaPor"})
    Optional<Averia> findConDatosById(Long id);

    /** RN-05: la avería abierta de una máquina, si la hay. */
    Optional<Averia> findFirstByMaquinaIdAndEstadoIn(Long maquinaId, Collection<EstadoAveria> estados);

    /** ¿Tiene la máquina alguna avería abierta? Decide si vuelve a OPERATIVA o sigue AVERIADA. */
    boolean existsByMaquinaIdAndEstadoIn(Long maquinaId, Collection<EstadoAveria> estados);

    long countByEstado(EstadoAveria estado);
}
