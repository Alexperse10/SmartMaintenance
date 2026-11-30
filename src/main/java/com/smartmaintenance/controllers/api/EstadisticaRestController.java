package com.smartmaintenance.controllers.api;

import com.smartmaintenance.dto.ResumenDTO;
import com.smartmaintenance.services.EstadisticaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Parte REST de la aplicación híbrida: devuelve JSON (no vistas) para las gráficas del dashboard.
 * Pendientes (U8): /averias-por-mes, /preventivo-correctivo y /averias-por-maquina.
 */
@RestController
@RequestMapping("/api/estadisticas")
@RequiredArgsConstructor
public class EstadisticaRestController {

    private final EstadisticaService estadisticaService;

    @GetMapping("/resumen")
    public ResumenDTO resumen() {
        return estadisticaService.resumen();
    }
}
