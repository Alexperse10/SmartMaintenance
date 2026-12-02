package com.smartmaintenance.repositories;

import com.smartmaintenance.model.Repuesto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Capa de persistencia del inventario de repuestos. */
public interface RepuestoRepository extends JpaRepository<Repuesto, Long> {

    List<Repuesto> findAllByOrderByCodigoAsc();

    Optional<Repuesto> findByCodigo(String codigo);

    /**
     * RN-14: repuestos en su stock mínimo o por debajo (filtro de P12 y, más adelante, aviso del dashboard).
     * Compara dos columnas de la misma fila, y eso no se puede expresar con el nombre del método: por eso @Query (JPQL).
     */
    @Query("SELECT r FROM Repuesto r WHERE r.stock <= r.stockMinimo ORDER BY r.codigo")
    List<Repuesto> findConStockBajo();

    /** Repuestos con más stock que el indicado (con 0: los que quedan en el almacén). */
    List<Repuesto> findByStockGreaterThanOrderByCodigoAsc(int stock);
}
