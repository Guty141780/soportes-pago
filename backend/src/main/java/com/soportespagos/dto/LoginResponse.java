package com.soportespagos.dto;

public record LoginResponse(
        String token,
        String tokenType
) {
}
