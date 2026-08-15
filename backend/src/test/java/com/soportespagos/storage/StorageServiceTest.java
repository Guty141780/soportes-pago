package com.soportespagos.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.soportespagos.exception.ArchivoInvalidoException;
import com.soportespagos.exception.RecursoNoEncontradoException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

class StorageServiceTest {

    @TempDir
    private Path storagePath;

    private StorageService storageService;

    @BeforeEach
    void setUp() {
        storageService = new StorageService(new StorageProperties(storagePath, DataSize.ofMegabytes(10)));
    }

    @Test
    void guardaPdfValido() {
        MockMultipartFile file = new MockMultipartFile(
                "archivo",
                "soporte.pdf",
                "application/pdf",
                "%PDF-1.4 contenido".getBytes()
        );

        StoredFile storedFile = storageService.store(file);

        assertThat(storedFile.nombreOriginal()).isEqualTo("soporte.pdf");
        assertThat(storedFile.nombreArchivo()).isNotEqualTo("soporte.pdf");
        assertThat(storedFile.nombreArchivo()).endsWith(".pdf");
        assertThat(storedFile.tipoArchivo()).isEqualTo("application/pdf");
        assertThat(Files.exists(Path.of(storedFile.rutaStorage()))).isTrue();
    }

    @Test
    void guardaJpgValido() {
        MockMultipartFile file = new MockMultipartFile(
                "archivo",
                "foto.jpg",
                "image/jpeg",
                new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00}
        );

        StoredFile storedFile = storageService.store(file);

        assertThat(storedFile.nombreOriginal()).isEqualTo("foto.jpg");
        assertThat(storedFile.nombreArchivo()).endsWith(".jpg");
        assertThat(storedFile.tipoArchivo()).isEqualTo("image/jpeg");
        assertThat(Files.exists(Path.of(storedFile.rutaStorage()))).isTrue();
    }

    @Test
    void rechazaTipoNoPermitido() {
        MockMultipartFile file = new MockMultipartFile(
                "archivo",
                "nota.txt",
                "text/plain",
                "contenido".getBytes()
        );

        assertThatThrownBy(() -> storageService.store(file))
                .isInstanceOf(ArchivoInvalidoException.class);
    }

    @Test
    void rechazaArchivoVacio() {
        MockMultipartFile file = new MockMultipartFile(
                "archivo",
                "soporte.pdf",
                "application/pdf",
                new byte[0]
        );

        assertThatThrownBy(() -> storageService.store(file))
                .isInstanceOf(ArchivoInvalidoException.class);
    }

    @Test
    void rechazaArchivoMayorADiezMb() {
        byte[] content = new byte[(int) DataSize.ofMegabytes(10).toBytes() + 1];
        MockMultipartFile file = new MockMultipartFile(
                "archivo",
                "soporte.pdf",
                "application/pdf",
                content
        );

        assertThatThrownBy(() -> storageService.store(file))
                .isInstanceOfSatisfying(ArchivoInvalidoException.class, exception ->
                        assertThat(exception.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE));
    }

    @Test
    void cargaPdfComoResource() throws IOException {
        Path file = storagePath.resolve("soporte.pdf");
        Files.writeString(file, "%PDF-1.4 contenido");

        StoredResource resource = storageService.loadAsResource(
                file.toString(),
                "soporte.pdf",
                "application/pdf"
        );

        assertThat(resource.contentType()).isEqualTo("application/pdf");
        assertThat(resource.filename()).isEqualTo("soporte.pdf");
        assertThat(resource.resource().exists()).isTrue();
    }

    @Test
    void cargarArchivoInexistenteDevuelveErrorControlado() {
        Path file = storagePath.resolve("no-existe.pdf");

        assertThatThrownBy(() -> storageService.loadAsResource(file.toString(), "no-existe.pdf", "application/pdf"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void cargarArchivoFueraDelStorageRechazaPathTraversal() throws IOException {
        Path outsideFile = Files.createTempFile("outside-storage", ".pdf");
        Files.writeString(outsideFile, "%PDF-1.4 contenido");

        try {
            assertThatThrownBy(() -> storageService.loadAsResource(outsideFile.toString(), "outside.pdf", "application/pdf"))
                    .isInstanceOf(ArchivoInvalidoException.class);
        } finally {
            Files.deleteIfExists(outsideFile);
        }
    }
}
