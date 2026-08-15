package com.soportespagos.dto;

public record PersonaResumenResponse(
        Long id,
        String numeroCelular,
        String nombre,
        String apellido
) {
}
