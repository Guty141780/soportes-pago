package com.soportespagos.dto;

public record CargueMasivoFilaError(
        int fila,
        String numeroCelular,
        String numeroBoleta,
        String mensaje
) {
}
