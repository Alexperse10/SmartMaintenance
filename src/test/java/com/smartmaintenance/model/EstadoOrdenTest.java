package com.smartmaintenance.model;

import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.model.enums.Periodicidad;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas unitarias de las reglas guardadas en los enums (RN-07 y RN-11). No necesitan base de datos. */
class EstadoOrdenTest {

    @Test
    void transicionesPermitidas() {
        assertTrue(EstadoOrden.PENDIENTE.puedePasarA(EstadoOrden.ASIGNADA));
        assertTrue(EstadoOrden.ASIGNADA.puedePasarA(EstadoOrden.EN_CURSO));
        assertTrue(EstadoOrden.EN_CURSO.puedePasarA(EstadoOrden.FINALIZADA));
        assertTrue(EstadoOrden.ASIGNADA.puedePasarA(EstadoOrden.CANCELADA));
    }

    @Test
    void transicionesProhibidas() {
        assertFalse(EstadoOrden.PENDIENTE.puedePasarA(EstadoOrden.FINALIZADA));
        assertFalse(EstadoOrden.EN_CURSO.puedePasarA(EstadoOrden.CANCELADA));
        assertFalse(EstadoOrden.FINALIZADA.puedePasarA(EstadoOrden.EN_CURSO));
        assertFalse(EstadoOrden.CANCELADA.puedePasarA(EstadoOrden.ASIGNADA));
    }

    @Test
    void diasDeCadaPeriodicidad() {
        assertEquals(7, Periodicidad.SEMANAL.getDias());
        assertEquals(90, Periodicidad.TRIMESTRAL.getDias());
        assertEquals(365, Periodicidad.ANUAL.getDias());
    }
}
