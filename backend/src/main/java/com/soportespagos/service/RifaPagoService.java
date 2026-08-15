package com.soportespagos.service;

import com.soportespagos.dto.EstadoPago;
import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.EstadoSoporte;
import com.soportespagos.exception.RecursoNoEncontradoException;
import com.soportespagos.exception.ReglaNegocioException;
import com.soportespagos.repository.BoletaRepository;
import com.soportespagos.repository.SoporteRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class RifaPagoService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final BoletaRepository boletaRepository;
    private final SoporteRepository soporteRepository;

    public RifaPagoService(BoletaRepository boletaRepository, SoporteRepository soporteRepository) {
        this.boletaRepository = boletaRepository;
        this.soporteRepository = soporteRepository;
    }

    public RifaPagoResumen calcularResumen(Boleta boleta) {
        return construirResumen(boleta);
    }

    public RifaPagoResumen calcularResumenConBloqueo(Boleta boleta) {
        if (boleta == null || boleta.getId() == null) {
            throw new ReglaNegocioException("BOLETA_REQUERIDA", "La boleta es obligatoria");
        }
        Boleta bloqueada = boletaRepository.findByIdForUpdate(boleta.getId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "BOLETA_NO_ENCONTRADA",
                        "La boleta indicada no existe"
                ));
        return construirResumen(bloqueada);
    }

    public void validarValorAbonado(BigDecimal valorAbonado) {
        if (valorAbonado == null || valorAbonado.compareTo(ZERO) <= 0) {
            throw new ReglaNegocioException("VALOR_ABONADO_INVALIDO", "El valor abonado debe ser mayor que cero");
        }
    }

    public RifaPagoResumen validarNoSuperaValorBoleta(Boleta boleta, BigDecimal valorAbonado) {
        validarValorAbonado(valorAbonado);
        RifaPagoResumen resumen = calcularResumenConBloqueo(boleta);
        if (resumen.valorAprobado().add(valorAbonado).compareTo(resumen.valorBoleta()) > 0) {
            throw new ReglaNegocioException(
                    "VALOR_ABONADO_SUPERA_SALDO",
                    "El valor abonado supera el saldo restante de la boleta"
            );
        }
        return resumen;
    }

    private RifaPagoResumen construirResumen(Boleta boleta) {
        BigDecimal valorBoleta = obtenerValorBoleta(boleta);
        BigDecimal valorAprobado = sumarPorEstado(boleta.getId(), EstadoSoporte.APROBADO);
        BigDecimal valorPendienteRevision = sumarPorEstado(boleta.getId(), EstadoSoporte.PENDIENTE);
        BigDecimal saldoRestante = valorBoleta.subtract(valorAprobado);
        EstadoPago estadoPago = saldoRestante.compareTo(ZERO) <= 0
                ? EstadoPago.PAGADA
                : EstadoPago.PENDIENTE;

        return new RifaPagoResumen(
                valorBoleta,
                valorAprobado,
                valorPendienteRevision,
                saldoRestante.max(ZERO),
                estadoPago
        );
    }

    private BigDecimal obtenerValorBoleta(Boleta boleta) {
        if (boleta == null || boleta.getValorBoleta() == null || boleta.getValorBoleta().compareTo(ZERO) <= 0) {
            throw new ReglaNegocioException(
                    "VALOR_BOLETA_INVALIDO",
                    "La boleta no tiene un valor valido"
            );
        }
        return boleta.getValorBoleta();
    }

    private BigDecimal sumarPorEstado(Long idBoleta, EstadoSoporte estado) {
        BigDecimal total = soporteRepository.sumValorAbonadoByBoletaIdAndEstado(idBoleta, estado);
        return total == null ? ZERO : total;
    }
}
