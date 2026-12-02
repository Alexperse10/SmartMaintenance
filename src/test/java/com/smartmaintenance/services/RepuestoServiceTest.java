package com.smartmaintenance.services;

import com.smartmaintenance.dto.RepuestoDTO;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import com.smartmaintenance.model.Repuesto;
import com.smartmaintenance.repositories.RepuestoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Pruebas unitarias de RepuestoService (CU-14): alta, edición sin tocar el stock, entradas y filtro RN-14. */
@ExtendWith(MockitoExtension.class)
class RepuestoServiceTest {

    @Mock private RepuestoRepository repuestoRepository;

    @InjectMocks
    private RepuestoService repuestoService;

    private static Repuesto repuesto(Long id, String codigo, int stock) {
        Repuesto r = new Repuesto();
        r.setId(id);
        r.setCodigo(codigo);
        r.setStock(stock);
        r.setStockMinimo(2);
        return r;
    }

    private static RepuestoDTO dto(String codigo, Integer stock) {
        RepuestoDTO dto = new RepuestoDTO();
        dto.setCodigo(codigo);
        dto.setDescripcion("  Correa trapezoidal A-42  ");
        dto.setStock(stock);
        dto.setStockMinimo(3);
        dto.setPrecio(new BigDecimal("12.90"));
        dto.setProveedor("   ");
        return dto;
    }

    @Test
    void elFiltroDeStockBajoUsaLaConsultaQueComparaStockYMinimo() {
        List<Repuesto> bajos = List.of(repuesto(2L, "REP-0002", 1));
        when(repuestoRepository.findConStockBajo()).thenReturn(bajos);

        assertSame(bajos, repuestoService.listar(true));
        verify(repuestoRepository, never()).findAllByOrderByCodigoAsc();
    }

    @Test
    void crearGuardaLosDatosLimpiosYElStockInicial() {
        when(repuestoRepository.findByCodigo("COR-A42")).thenReturn(Optional.empty());
        when(repuestoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Repuesto creado = repuestoService.crear(dto("COR-A42", 5));

        assertEquals("Correa trapezoidal A-42", creado.getDescripcion());
        assertEquals(5, creado.getStock());
        assertEquals(3, creado.getStockMinimo());
        assertNull(creado.getProveedor(), "Un proveedor en blanco se guarda como null");
    }

    @Test
    void noSeCreaSinStockInicialNiConReferenciaRepetida() {
        assertThrows(ReglaNegocioException.class, () -> repuestoService.crear(dto("COR-A42", null)));

        when(repuestoRepository.findByCodigo("REP-0001")).thenReturn(Optional.of(repuesto(1L, "REP-0001", 6)));
        assertThrows(ReglaNegocioException.class, () -> repuestoService.crear(dto("REP-0001", 5)));
        verify(repuestoRepository, never()).save(any());
    }

    @Test
    void editarNoCambiaElStockAunqueLlegueEnElFormulario() {
        Repuesto r = repuesto(1L, "REP-0001", 6);
        when(repuestoRepository.findById(1L)).thenReturn(Optional.of(r));
        when(repuestoRepository.findByCodigo("REP-0001")).thenReturn(Optional.of(r)); // su propia referencia: vale

        repuestoService.editar(1L, dto("REP-0001", 999));

        assertEquals(6, r.getStock());
        assertEquals(3, r.getStockMinimo());
    }

    @Test
    void laEntradaSumaUnidadesYSoloAceptaCantidadesValidas() {
        Repuesto r = repuesto(1L, "REP-0001", 6);
        when(repuestoRepository.findById(1L)).thenReturn(Optional.of(r));

        repuestoService.registrarEntrada(1L, 10);
        assertEquals(16, r.getStock());

        assertThrows(ReglaNegocioException.class, () -> repuestoService.registrarEntrada(1L, 0));
        assertThrows(ReglaNegocioException.class, () -> repuestoService.registrarEntrada(1L, null));
        assertThrows(ReglaNegocioException.class,
                () -> repuestoService.registrarEntrada(1L, RepuestoService.MAX_ENTRADA + 1));
        assertEquals(16, r.getStock());
    }
}
