package com.smartmaintenance.model;

import com.smartmaintenance.model.enums.EstadoAveria;
import org.junit.jupiter.api.Test;

import static com.smartmaintenance.model.enums.EstadoAveria.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ciclo de vida de una avería: PENDIENTE -> ASIGNADA -> EN_REPARACION -> RESUELTA -> CERRADA. */
class EstadoAveriaTest {

    @Test
    void transicionesPermitidas() {
        assertTrue(PENDIENTE.puedePasarA(ASIGNADA));
        assertTrue(ASIGNADA.puedePasarA(EN_REPARACION));
        assertTrue(EN_REPARACION.puedePasarA(RESUELTA));
        assertTrue(RESUELTA.puedePasarA(CERRADA));
    }

    @Test
    void alCancelarSuOrdenLaAveriaSeCierraSinResolver() {
        assertTrue(PENDIENTE.puedePasarA(CERRADA));
        assertTrue(ASIGNADA.puedePasarA(CERRADA));
        assertFalse(EN_REPARACION.puedePasarA(CERRADA), "Si ya se está reparando, la orden no se puede cancelar");
    }

    @Test
    void noSePuedeSaltarNiVolverAtras() {
        assertFalse(PENDIENTE.puedePasarA(RESUELTA));
        assertFalse(RESUELTA.puedePasarA(PENDIENTE));
        for (EstadoAveria e : values()) {
            assertFalse(CERRADA.puedePasarA(e), "Una avería cerrada ya no cambia");
        }
    }

    @Test
    void lasAbiertasSonLasNoResueltas() {
        assertTrue(ABIERTOS.contains(PENDIENTE) && ABIERTOS.contains(ASIGNADA) && ABIERTOS.contains(EN_REPARACION));
        assertFalse(ABIERTOS.contains(RESUELTA) || ABIERTOS.contains(CERRADA));
    }
}
