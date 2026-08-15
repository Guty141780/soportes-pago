package com.soportespagos.service;

import com.soportespagos.dto.EstadoPago;
import java.math.BigDecimal;

public record RifaPagoResumen(
        BigDecimal valorBoleta,
        BigDecimal valorAprobado,
        BigDecimal valorPendienteRevision,
        BigDecimal saldoRestante,
        EstadoPago estadoPago
) {
}
