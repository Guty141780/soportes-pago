package com.soportespagos.storage;

import com.soportespagos.exception.ArchivoInvalidoException;
import com.soportespagos.exception.RecursoNoEncontradoException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

@Service
public class StorageService {

    private static final Map<String, String> ALLOWED_MIME_TYPES = Map.of(
            "application/pdf", "pdf",
            "image/jpeg", "jpg",
            "image/jpg", "jpg"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg");
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes();

    private final StorageProperties storageProperties;

    public StorageService(StorageProperties storageProperties) {
        this.storageProperties = storageProperties;
    }

    public Path getStorageRoot() {
        return storageProperties.path().toAbsolutePath().normalize();
    }

    public DataSize getMaxFileSize() {
        return storageProperties.maxFileSize();
    }

    public StoredFile store(MultipartFile file) {
        validateFile(file);

        String originalFilename = sanitizeOriginalFilename(file.getOriginalFilename());
        String extension = getExtension(originalFilename);
        String physicalFilename = UUID.randomUUID() + "." + extension;
        Path storageRoot = getStorageRoot();
        Path target = storageRoot.resolve(physicalFilename).normalize();

        if (!target.startsWith(storageRoot)) {
            throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "Nombre de archivo invalido");
        }

        try {
            Files.createDirectories(storageRoot);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new ArchivoInvalidoException("ARCHIVO_NO_GUARDADO", "No fue posible guardar el archivo");
        }

        return new StoredFile(
                physicalFilename,
                originalFilename,
                target.toString(),
                normalizeContentType(file.getContentType()),
                file.getSize()
        );
    }

    public void deleteIfExists(StoredFile storedFile) {
        if (storedFile == null || !StringUtils.hasText(storedFile.rutaStorage())) {
            return;
        }

        try {
            Path path = Path.of(storedFile.rutaStorage()).toAbsolutePath().normalize();
            if (path.startsWith(getStorageRoot())) {
                Files.deleteIfExists(path);
            }
        } catch (IOException exception) {
            // Best effort cleanup; the database transaction remains the source of truth.
        }
    }

    public StoredResource loadAsResource(String rutaStorage, String nombreOriginal, String tipoArchivo) {
        Path storedPath = resolveStoredPath(rutaStorage);
        try {
            Resource resource = new UrlResource(storedPath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new RecursoNoEncontradoException("ARCHIVO_NO_ENCONTRADO", "El archivo solicitado no existe");
            }
            return new StoredResource(resource, tipoArchivo, sanitizeOriginalFilename(nombreOriginal));
        } catch (MalformedURLException exception) {
            throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "Ruta de archivo invalida");
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null) {
            throw new ArchivoInvalidoException("ARCHIVO_REQUERIDO", "Debes enviar un archivo");
        }
        if (file.isEmpty() || file.getSize() == 0) {
            throw new ArchivoInvalidoException("ARCHIVO_VACIO", "El archivo no puede estar vacio");
        }
        if (file.getSize() > getMaxFileSize().toBytes()) {
            throw new ArchivoInvalidoException(
                    "ARCHIVO_DEMASIADO_GRANDE",
                    "El archivo supera el tamano maximo permitido",
                    HttpStatus.PAYLOAD_TOO_LARGE
            );
        }

        String originalFilename = sanitizeOriginalFilename(file.getOriginalFilename());
        String extension = getExtension(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ArchivoInvalidoException("EXTENSION_NO_PERMITIDA", "Extension de archivo no permitida");
        }

        String contentType = normalizeContentType(file.getContentType());
        if (!ALLOWED_MIME_TYPES.containsKey(contentType)) {
            throw new ArchivoInvalidoException("TIPO_ARCHIVO_NO_PERMITIDO", "Tipo de archivo no permitido");
        }

        validateContentSignature(file, contentType);
    }

    private Path resolveStoredPath(String rutaStorage) {
        if (!StringUtils.hasText(rutaStorage)) {
            throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "Ruta de archivo invalida");
        }

        Path storageRoot = getStorageRoot();
        Path storedPath = Path.of(rutaStorage).toAbsolutePath().normalize();
        if (!storedPath.startsWith(storageRoot)) {
            throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "Ruta de archivo fuera del storage permitido");
        }
        if (!Files.exists(storedPath) || !Files.isRegularFile(storedPath)) {
            throw new RecursoNoEncontradoException("ARCHIVO_NO_ENCONTRADO", "El archivo solicitado no existe");
        }

        try {
            Path realRoot = storageRoot.toRealPath();
            Path realStoredPath = storedPath.toRealPath();
            if (!realStoredPath.startsWith(realRoot)) {
                throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "Ruta de archivo fuera del storage permitido");
            }
            return realStoredPath;
        } catch (IOException exception) {
            throw new RecursoNoEncontradoException("ARCHIVO_NO_ENCONTRADO", "El archivo solicitado no existe");
        }
    }

    private void validateContentSignature(MultipartFile file, String contentType) {
        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = inputStream.readNBytes(8);
            if (contentType.equals("application/pdf") && !startsWith(header, PDF_SIGNATURE)) {
                throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "El contenido no corresponde a un PDF valido");
            }
            if ((contentType.equals("image/jpeg") || contentType.equals("image/jpg")) && !isJpeg(header)) {
                throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "El contenido no corresponde a una imagen JPG valida");
            }
        } catch (IOException exception) {
            throw new ArchivoInvalidoException("ARCHIVO_INVALIDO", "No fue posible validar el archivo");
        }
    }

    private boolean startsWith(byte[] value, byte[] prefix) {
        if (value.length < prefix.length) {
            return false;
        }
        for (int index = 0; index < prefix.length; index++) {
            if (value[index] != prefix[index]) {
                return false;
            }
        }
        return true;
    }

    private boolean isJpeg(byte[] header) {
        return header.length >= 3
                && Byte.toUnsignedInt(header[0]) == 0xFF
                && Byte.toUnsignedInt(header[1]) == 0xD8
                && Byte.toUnsignedInt(header[2]) == 0xFF;
    }

    private String sanitizeOriginalFilename(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            return "archivo";
        }
        String normalized = originalFilename.replace('\\', '/');
        String filename = StringUtils.getFilename(normalized);
        return StringUtils.hasText(filename) ? filename : "archivo";
    }

    private String getExtension(String filename) {
        String extension = StringUtils.getFilenameExtension(filename);
        if (!StringUtils.hasText(extension)) {
            throw new ArchivoInvalidoException("EXTENSION_REQUERIDA", "El archivo debe tener extension");
        }
        return extension.toLowerCase(Locale.ROOT);
    }

    private String normalizeContentType(String contentType) {
        return StringUtils.hasText(contentType) ? contentType.toLowerCase(Locale.ROOT).trim() : "";
    }
}
