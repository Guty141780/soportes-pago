package com.soportespagos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RechazarSoporteRequest(
        @NotBlank
        @Size(max = 500)
        String motivo
) {
}
