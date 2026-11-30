package com.smartmaintenance.repositories;

import com.smartmaintenance.model.Repuesto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Capa de persistencia del inventario de repuestos. */
public interface RepuestoRepository extends JpaRepository<Repuesto, Long> {

    List<Repuesto> findAllByOrderByCodigoAsc();
}
