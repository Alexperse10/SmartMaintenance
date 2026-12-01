package com.smartmaintenance.services;

import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de FotoService. @TempDir crea una carpeta temporal para cada prueba,
 * así no se escriben archivos en el proyecto.
 */
class FotoServiceTest {

    @TempDir
    Path carpeta;

    private static final byte[] CABECERA_PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A};
    private static final byte[] CABECERA_JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

    private FotoService servicio() {
        return new FotoService(carpeta.toString());
    }

    @Test
    void guardaUnPngConUnNombreNuevo() throws Exception {
        String nombre = servicio().guardar(new MockMultipartFile("foto", "mi foto.png", "image/png", CABECERA_PNG));

        assertTrue(nombre.endsWith(".png"));
        assertFalse(nombre.contains("mi foto"), "El nombre lo genera el servidor");
        assertTrue(Files.exists(carpeta.resolve(nombre)));
    }

    @Test
    void elTipoSeDecidePorElContenidoNoPorLaExtension() {
        String nombre = servicio().guardar(new MockMultipartFile("foto", "foto.png", "image/png", CABECERA_JPG));
        assertTrue(nombre.endsWith(".jpg"));
    }

    @Test
    void rechazaUnArchivoQueNoEsImagenAunqueDigaQueLoEs() {
        MockMultipartFile falso = new MockMultipartFile("foto", "virus.jpg", "image/jpeg", "<script>".getBytes());
        assertThrows(ReglaNegocioException.class, () -> servicio().guardar(falso));
    }

    @Test
    void rechazaFotosDeMasDe2Mb() {
        byte[] grande = new byte[(int) FotoService.TAMANO_MAXIMO + 1];
        System.arraycopy(CABECERA_JPG, 0, grande, 0, CABECERA_JPG.length);
        assertThrows(ReglaNegocioException.class,
                () -> servicio().guardar(new MockMultipartFile("foto", "grande.jpg", "image/jpeg", grande)));
    }

    @Test
    void noDejaLeerFueraDeLaCarpeta() {
        assertThrows(RecursoNoEncontradoException.class, () -> servicio().cargar("../../pom.xml"));
    }
}
