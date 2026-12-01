package com.smartmaintenance.repositories;

import com.smartmaintenance.model.CambioEstadoOrden;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Capa de persistencia de los cambios de estado de las órdenes (RN-08).
 * Los cambios se guardan en cascada al guardar la orden; este repositorio sirve para consultarlos.
 */
public interface CambioEstadoOrdenRepository extends JpaRepository<CambioEstadoOrden, Long> {

    /** Línea de tiempo de una orden, de la más antigua a la más reciente, con el usuario que hizo cada cambio. */
    @EntityGraph(attributePaths = "usuario")
    List<CambioEstadoOrden> findByOrdenIdOrderByFechaAsc(Long ordenId);
}
