package com.soportespagos.dto;

import com.soportespagos.entity.EstadoSoporte;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SoporteResponse(
        Long id,
        Long idBoleta,
        String numeroBoleta,
        String nombreOriginal,
        String tipoArchivo,
        Long tamanoBytes,
        BigDecimal valorAbonado,
        EstadoSoporte estado,
        String motivoRechazo,
        LocalDateTime fechaSubida,
        LocalDateTime fechaRevision
) {
}
