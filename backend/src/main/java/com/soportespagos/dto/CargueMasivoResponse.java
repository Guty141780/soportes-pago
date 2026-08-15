package com.soportespagos.dto;

import java.util.List;

public record CargueMasivoResponse(
        int filasProcesadas,
        int personasCreadas,
        int personasReutilizadas,
        int boletasCreadas,
        int filasConError,
        List<CargueMasivoFilaError> errores
) {
}
