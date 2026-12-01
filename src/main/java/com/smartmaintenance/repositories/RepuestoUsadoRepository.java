package com.smartmaintenance.repositories;

import com.smartmaintenance.model.RepuestoUsado;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Capa de persistencia de los repuestos consumidos en las órdenes.
 * Al insertar una fila, el trigger trg_descontar_stock de MySQL resta la cantidad del stock (RN-14).
 */
public interface RepuestoUsadoRepository extends JpaRepository<RepuestoUsado, Long> {

    /** Repuestos usados en una orden, con los datos de cada repuesto (código, descripción, precio). */
    @EntityGraph(attributePaths = "repuesto")
    List<RepuestoUsado> findByOrdenId(Long ordenId);

    /** Para saber si un repuesto se ha usado alguna vez antes de permitir borrarlo. */
    boolean existsByRepuestoId(Long repuestoId);
}
