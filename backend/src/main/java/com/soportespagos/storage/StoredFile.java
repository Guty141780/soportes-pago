package com.soportespagos.storage;

public record StoredFile(
        String nombreArchivo,
        String nombreOriginal,
        String rutaStorage,
        String tipoArchivo,
        long tamanoBytes
) {
}
