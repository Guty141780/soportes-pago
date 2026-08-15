package com.soportespagos.dto;

public record ErrorResponse(
        String code,
        String message
) {
}
