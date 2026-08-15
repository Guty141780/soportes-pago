package com.soportespagos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.soportespagos.dto.EstadoPago;
import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.EstadoSoporte;
import com.soportespagos.exception.ReglaNegocioException;
import com.soportespagos.repository.BoletaRepository;
import com.soportespagos.repository.SoporteRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RifaPagoServiceTest {

    @Mock
    private BoletaRepository boletaRepository;

    @Mock
    private SoporteRepository soporteRepository;

    private RifaPagoService service;

    @BeforeEach
    void setUp() {
        service = new RifaPagoService(boletaRepository, soporteRepository);
    }

    @Test
    void calculaResumenPorValorDeLaBoleta() {
        Boleta boleta = boleta(10L, "100000.00");
        when(soporteRepository.sumValorAbonadoByBoletaIdAndEstado(10L, EstadoSoporte.APROBADO))
                .thenReturn(new BigDecimal("60000.00"));
        when(soporteRepository.sumValorAbonadoByBoletaIdAndEstado(10L, EstadoSoporte.PENDIENTE))
                .thenReturn(new BigDecimal("20000.00"));

        RifaPagoResumen resumen = service.calcularResumen(boleta);

        assertThat(resumen.valorBoleta()).isEqualByComparingTo("100000.00");
        assertThat(resumen.valorAprobado()).isEqualByComparingTo("60000.00");
        assertThat(resumen.valorPendienteRevision()).isEqualByComparingTo("20000.00");
        assertThat(resumen.saldoRestante()).isEqualByComparingTo("40000.00");
        assertThat(resumen.estadoPago()).isEqualTo(EstadoPago.PENDIENTE);
    }

    @Test
    void marcaPagadaCuandoSaldoEsCero() {
        Boleta boleta = boleta(11L, "150000.00");
        when(soporteRepository.sumValorAbonadoByBoletaIdAndEstado(11L, EstadoSoporte.APROBADO))
                .thenReturn(new BigDecimal("150000.00"));
        when(soporteRepository.sumValorAbonadoByBoletaIdAndEstado(11L, EstadoSoporte.PENDIENTE))
                .thenReturn(BigDecimal.ZERO);

        RifaPagoResumen resumen = service.calcularResumen(boleta);

        assertThat(resumen.saldoRestante()).isEqualByComparingTo("0");
        assertThat(resumen.estadoPago()).isEqualTo(EstadoPago.PAGADA);
    }

    @Test
    void rechazaAbonoQueSuperaSaldoAprobado() {
        Boleta boleta = boleta(12L, "100000.00");
        when(boletaRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(boleta));
        when(soporteRepository.sumValorAbonadoByBoletaIdAndEstado(12L, EstadoSoporte.APROBADO))
                .thenReturn(new BigDecimal("80000.00"));
        when(soporteRepository.sumValorAbonadoByBoletaIdAndEstado(12L, EstadoSoporte.PENDIENTE))
                .thenReturn(new BigDecimal("5000.00"));

        assertThatThrownBy(() -> service.validarNoSuperaValorBoleta(boleta, new BigDecimal("30000.00")))
                .isInstanceOf(ReglaNegocioException.class);
    }

    private Boleta boleta(Long id, String valor) {
        Boleta boleta = new Boleta();
        boleta.setNumeroBoleta("B-" + id);
        boleta.setValorBoleta(new BigDecimal(valor));
        try {
            var field = Boleta.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(boleta, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
        return boleta;
    }
}
