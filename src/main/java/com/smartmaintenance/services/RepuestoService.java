package com.smartmaintenance.services;

import com.smartmaintenance.dto.RepuestoDTO;
import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Repuesto;
import com.smartmaintenance.repositories.RepuestoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Capa de negocio del almacén de repuestos (CU-14, pantalla P12).
 * El consumo de repuestos en las órdenes está en OrdenTrabajoService (CU-15).
 */
@Service
@RequiredArgsConstructor
public class RepuestoService {

    /** Máximo de unidades en una sola entrada de stock (evita errores al teclear, p. ej. 10000 en vez de 100). */
    static final int MAX_ENTRADA = 10000;

    private final RepuestoRepository repuestoRepository;

    /** Todos los repuestos o, con el filtro, solo los que están en el mínimo o por debajo (RN-14). */
    @Transactional(readOnly = true)
    public List<Repuesto> listar(boolean soloStockBajo) {
        return soloStockBajo
                ? repuestoRepository.findConStockBajo()
                : repuestoRepository.findAllByOrderByCodigoAsc();
    }

    @Transactional(readOnly = true)
    public Repuesto buscarPorId(Long id) {
        return repuestoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el repuesto " + id));
    }

    /** Datos actuales del repuesto para rellenar el formulario de edición. */
    @Transactional(readOnly = true)
    public RepuestoDTO aDTO(Long id) {
        Repuesto r = buscarPorId(id);
        RepuestoDTO dto = new RepuestoDTO();
        dto.setCodigo(r.getCodigo());
        dto.setDescripcion(r.getDescripcion());
        dto.setStock(r.getStock());
        dto.setStockMinimo(r.getStockMinimo());
        dto.setPrecio(r.getPrecio());
        dto.setProveedor(r.getProveedor());
        return dto;
    }

    /** Alta: la referencia no se puede repetir y el stock inicial es obligatorio. */
    @Transactional
    public Repuesto crear(RepuestoDTO dto) {
        if (dto.getStock() == null) {
            throw new ReglaNegocioException("Indica el stock inicial (0 si todavía no hay unidades)");
        }
        comprobarCodigoLibre(dto.getCodigo(), null);
        Repuesto repuesto = new Repuesto();
        copiarDatos(dto, repuesto);
        repuesto.setStock(dto.getStock());
        return repuestoRepository.save(repuesto);
    }

    /**
     * Edición de los datos del repuesto. El stock NO se toca aquí (se ignora el del DTO):
     * solo cambia con registrarEntrada() y con el consumo en las órdenes.
     */
    @Transactional
    public Repuesto editar(Long id, RepuestoDTO dto) {
        Repuesto repuesto = buscarPorId(id);
        comprobarCodigoLibre(dto.getCodigo(), id);
        copiarDatos(dto, repuesto);
        return repuesto; // dirty checking: Hibernate guarda los cambios al terminar la transacción
    }

    /** Entrada de stock: llega un pedido y se suman las unidades. */
    @Transactional
    public Repuesto registrarEntrada(Long id, Integer cantidad) {
        if (cantidad == null || cantidad < 1 || cantidad > MAX_ENTRADA) {
            throw new ReglaNegocioException("La entrada debe ser de 1 a " + MAX_ENTRADA + " unidades");
        }
        Repuesto repuesto = buscarPorId(id);
        repuesto.setStock(repuesto.getStock() + cantidad);
        return repuesto;
    }

    // ---------------------------------------------------------------- Métodos auxiliares

    /** La referencia es única (también en la BD). idActual es el propio repuesto al editar (null en el alta). */
    private void comprobarCodigoLibre(String codigo, Long idActual) {
        repuestoRepository.findByCodigo(codigo.trim())
                .filter(otro -> !otro.getId().equals(idActual))
                .ifPresent(otro -> {
                    throw new ReglaNegocioException("Ya existe un repuesto con la referencia " + codigo.trim());
                });
    }

    private void copiarDatos(RepuestoDTO dto, Repuesto repuesto) {
        repuesto.setCodigo(dto.getCodigo().trim());
        repuesto.setDescripcion(dto.getDescripcion().trim());
        repuesto.setStockMinimo(dto.getStockMinimo());
        repuesto.setPrecio(dto.getPrecio());
        repuesto.setProveedor(dto.getProveedor() == null || dto.getProveedor().isBlank() ? null : dto.getProveedor().trim());
    }
}
