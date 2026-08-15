package com.soportespagos.dto;

import com.soportespagos.entity.EstadoBoleta;
import java.math.BigDecimal;
import java.util.List;

public record BoletaResumenResponse(
        Long id,
        String numeroBoleta,
        EstadoBoleta estado,
        BigDecimal valorBoleta,
        BigDecimal valorAprobado,
        BigDecimal valorPendienteRevision,
        BigDecimal saldoRestante,
        EstadoPago estadoPago,
        List<SoporteResponse> soportes
) {
}
