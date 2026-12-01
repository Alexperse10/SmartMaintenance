package com.smartmaintenance.repositories;

import com.smartmaintenance.model.OrdenTrabajo;
import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.model.enums.TipoMantenimiento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Capa de persistencia de las órdenes de trabajo.
 * Las consultas que van a una vista cargan con @EntityGraph las relaciones que esta muestra
 * (open-in-view=false: la vista no puede cargarlas después).
 */
public interface OrdenTrabajoRepository extends JpaRepository<OrdenTrabajo, Long> {

    /** Listado del encargado con filtros (P09). Un filtro a null significa "todos". */
    @EntityGraph(attributePaths = {"maquina", "tecnico"})
    @Query("""
            SELECT o FROM OrdenTrabajo o
            WHERE o.estado IN :estados
              AND (:tipo IS NULL OR o.tipo = :tipo)
              AND (:tecnicoId IS NULL OR o.tecnico.id = :tecnicoId)
            ORDER BY o.fechaPrevista ASC, o.numero ASC
            """)
    List<OrdenTrabajo> buscar(@Param("estados") Collection<EstadoOrden> estados,
                              @Param("tipo") TipoMantenimiento tipo,
                              @Param("tecnicoId") Long tecnicoId);

    /** Detalle (P10) con todo lo que muestra la pantalla. */
    @EntityGraph(attributePaths = {"maquina", "tecnico", "averia", "plan"})
    Optional<OrdenTrabajo> findConDatosById(Long id);

    /**
     * Historial de una máquina = sus órdenes, de la más reciente a la más antigua.
     * @EntityGraph carga también el técnico en la misma consulta, para poder mostrarlo en la vista.
     */
    @EntityGraph(attributePaths = "tecnico")
    List<OrdenTrabajo> findByMaquinaIdOrderByFechaCreacionDesc(Long maquinaId);

    /** "Mis órdenes" del técnico (RN-15), las más urgentes primero. */
    @EntityGraph(attributePaths = "maquina")
    List<OrdenTrabajo> findByTecnicoEmailAndEstadoInOrderByFechaPrevistaAsc(String email, Collection<EstadoOrden> estados);

    long countByEstadoIn(Collection<EstadoOrden> estados);

    /** La orden correctiva de una avería (como mucho hay una, RN-05), con su técnico. */
    @EntityGraph(attributePaths = "tecnico")
    Optional<OrdenTrabajo> findByAveriaId(Long averiaId);

    boolean existsByAveriaId(Long averiaId);

    /** Órdenes de una máquina en ciertos estados (para no dar de baja una máquina con trabajo abierto). */
    long countByMaquinaIdAndEstadoIn(Long maquinaId, Collection<EstadoOrden> estados);

    /** ¿Tiene el plan alguna orden preventiva sin terminar? (para no desactivarlo con trabajo abierto). */
    boolean existsByPlanIdAndEstadoIn(Long planId, Collection<EstadoOrden> estados);

    /**
     * Último número del año con el formato OT-AAAA-NNNN. Cada "_" del LIKE es exactamente un carácter,
     * así no entra ningún número con otro formato (el evento sp_generar_preventivas usa este mismo).
     */
    @Query("SELECT MAX(o.numero) FROM OrdenTrabajo o WHERE o.numero LIKE :patron")
    String ultimoNumero(@Param("patron") String patron);
}
