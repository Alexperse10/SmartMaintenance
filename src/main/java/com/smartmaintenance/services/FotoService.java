package com.smartmaintenance.services;

import com.smartmaintenance.exceptions.RecursoNoEncontradoException;
import com.smartmaintenance.exceptions.ReglaNegocioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Guarda y lee las fotos de las averías en una carpeta del servidor (por defecto uploads/fotos,
 * que está en .gitignore). En la base de datos solo se guarda el nombre del archivo.
 *
 * Seguridad:
 *  - El tipo se comprueba leyendo los primeros bytes del archivo ("número mágico"),
 *    no fiándose de la extensión ni del Content-Type, que el cliente puede falsear.
 *  - El nombre lo genera el servidor (UUID), así nadie puede elegir la ruta ni adivinar otras fotos.
 *  - Al leer, se comprueba que la ruta no se sale de la carpeta (evita "../../").
 */
@Service
public class FotoService {

    /** CU-03, flujo 3b: como máximo 2 MB. */
    static final long TAMANO_MAXIMO = 2 * 1024 * 1024;

    private final Path carpeta;

    public FotoService(@Value("${app.fotos.dir:uploads/fotos}") String carpeta) {
        this.carpeta = Path.of(carpeta).toAbsolutePath().normalize();
    }

    /** Valida la foto, la guarda con un nombre nuevo y devuelve ese nombre. */
    public String guardar(MultipartFile foto) {
        if (foto.getSize() > TAMANO_MAXIMO) {
            throw new ReglaNegocioException("La foto no puede pesar más de 2 MB");
        }
        String extension = extensionSegunContenido(foto);
        String nombre = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(carpeta);
            foto.transferTo(carpeta.resolve(nombre));
        } catch (IOException e) {
            throw new UncheckedIOException("No se ha podido guardar la foto", e);
        }
        return nombre;
    }

    /** Devuelve el archivo de una foto guardada para enviarlo al navegador. */
    public Resource cargar(String nombre) {
        Path ruta = carpeta.resolve(nombre).normalize();
        if (!ruta.startsWith(carpeta) || !Files.isRegularFile(ruta)) {
            throw new RecursoNoEncontradoException("No existe la foto " + nombre);
        }
        return new FileSystemResource(ruta);
    }

    public MediaType tipo(String nombre) {
        return nombre.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
    }

    /** JPG empieza por FF D8 FF y PNG por 89 50 4E 47 ("‰PNG"). Cualquier otra cosa se rechaza. */
    private String extensionSegunContenido(MultipartFile foto) {
        byte[] b;
        try (InputStream entrada = foto.getInputStream()) {
            b = entrada.readNBytes(4);
        } catch (IOException e) {
            throw new UncheckedIOException("No se ha podido leer la foto", e);
        }
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length == 4 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "png";
        }
        throw new ReglaNegocioException("La foto debe ser una imagen JPG o PNG");
    }
}
