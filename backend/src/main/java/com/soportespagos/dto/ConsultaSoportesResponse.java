package com.soportespagos.dto;

import java.util.List;

public record ConsultaSoportesResponse(
        String numeroCelular,
        String nombre,
        String apellido,
        List<BoletaResumenResponse> boletas
) {
}
