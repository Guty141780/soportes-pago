package com.soportespagos.dto;

import com.soportespagos.entity.EstadoSoporte;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminSoporteResponse(
        Long id,
        PersonaResumenResponse persona,
        String nombreOriginal,
        String tipoArchivo,
        Long tamanoBytes,
        BigDecimal valorAbonado,
        EstadoSoporte estado,
        String motivoRechazo,
        LocalDateTime fechaSubida,
        LocalDateTime fechaRevision,
        AdministradorResumenResponse administradorRevision,
        Long idBoleta,
        String numeroBoleta,
        BigDecimal valorBoleta,
        BigDecimal valorAprobado,
        BigDecimal valorPendienteRevision,
        BigDecimal saldoRestante,
        EstadoPago estadoPago
) {
}
