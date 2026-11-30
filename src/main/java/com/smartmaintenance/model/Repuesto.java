package com.smartmaintenance.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Entidad JPA: pieza del inventario (tabla "repuestos"). */
@Entity
@Table(name = "repuestos")
@Getter
@Setter
@NoArgsConstructor
public class Repuesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 200)
    private String descripcion;

    /** Lo descuenta el trigger de MySQL al registrar un repuesto usado (RN-14). */
    private int stock;

    @Column(name = "stock_minimo")
    private int stockMinimo;

    @Column(precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(length = 100)
    private String proveedor;

    public boolean isStockBajo() {
        return stock <= stockMinimo;
    }
}
