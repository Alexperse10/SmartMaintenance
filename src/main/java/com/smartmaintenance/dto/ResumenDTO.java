package com.smartmaintenance.dto;

/**
 * DTO que devuelve GET /api/estadisticas/resumen en JSON:
 * los indicadores de las tarjetas del dashboard.
 * Es un record de Java: una clase inmutable con constructor, getters, equals y toString.
 */
public record ResumenDTO(
        long totalMaquinas,
        long operativas,
        long fueraServicio,
        long averiasPendientes,
        long ordenesAbiertas,
        long preventivasProximas,
        double mttrHoras,
        double mtbfDias
) {
}
