package com.smartmaintenance.services;

import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.OrdenTrabajo;
import com.smartmaintenance.model.enums.EstadoOrden;
import com.smartmaintenance.repositories.OrdenTrabajoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;

/**
 * Capa de negocio de las órdenes de trabajo: el núcleo de la aplicación (diciembre - enero).
 * Por implementar:
 *  - crearCorrectiva(averiaId, dto): número OT-AAAA-NNNN, RN-05 y RN-06.
 *  - empezar(id, email) y finalizar(id, dto, email): RN-07, RN-08, RN-09, RN-10 y RN-11.
 *  - registrarRepuesto(id, repuestoId, cantidad): RN-14.
 */
@Service
@RequiredArgsConstructor
public class OrdenTrabajoService {

    private final OrdenTrabajoRepository ordenTrabajoRepository;

    @Transactional(readOnly = true)
    public List<OrdenTrabajo> misOrdenes(String email) {
        return ordenTrabajoRepository.findByTecnicoEmailAndEstadoInOrderByFechaPrevistaAsc(
                email, EnumSet.of(EstadoOrden.ASIGNADA, EstadoOrden.EN_CURSO));
    }

    /** RN-07: comprueba que el cambio de estado está permitido antes de hacerlo. */
    void comprobarTransicion(OrdenTrabajo orden, EstadoOrden nuevo) {
        if (!orden.getEstado().puedePasarA(nuevo)) {
            throw new ReglaNegocioException("Una orden " + orden.getEstado() + " no puede pasar a " + nuevo);
        }
    }
}
