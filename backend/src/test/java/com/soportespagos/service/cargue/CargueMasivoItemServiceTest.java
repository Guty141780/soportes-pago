package com.soportespagos.service.cargue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.EstadoPersona;
import com.soportespagos.entity.Persona;
import com.soportespagos.exception.ReglaNegocioException;
import com.soportespagos.repository.BoletaRepository;
import com.soportespagos.repository.PersonaRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CargueMasivoItemServiceTest {

    @Mock
    private PersonaRepository personaRepository;

    @Mock
    private BoletaRepository boletaRepository;

    private CargueMasivoItemService service;

    @BeforeEach
    void setUp() {
        service = new CargueMasivoItemService(personaRepository, boletaRepository);
    }

    @Test
    void creaPersonaYBoletaCuandoNoExisten() {
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("B-001", new BigDecimal("100000.00"))).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.empty());
        when(personaRepository.saveAndFlush(any(Persona.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResultadoFilaCargue resultado = service.procesarFila(
                new CargueMasivoFila(2, "3001234567", "Ana", "Perez", "B-001", "100000")
        );

        assertThat(resultado.personaCreada()).isTrue();
        assertThat(resultado.boletaCreada()).isTrue();

        ArgumentCaptor<Persona> personaCaptor = ArgumentCaptor.forClass(Persona.class);
        verify(personaRepository).saveAndFlush(personaCaptor.capture());
        assertThat(personaCaptor.getValue().getNumeroCelular()).isEqualTo("3001234567");
        assertThat(personaCaptor.getValue().getEstado()).isEqualTo(EstadoPersona.ACTIVO);

        ArgumentCaptor<Boleta> boletaCaptor = ArgumentCaptor.forClass(Boleta.class);
        verify(boletaRepository).saveAndFlush(boletaCaptor.capture());
        assertThat(boletaCaptor.getValue().getValorBoleta()).isEqualByComparingTo(new BigDecimal("100000"));
    }

    @Test
    void reutilizaPersonaExistente() {
        Persona persona = new Persona();
        persona.setNumeroCelular("3001234567");
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("B-002", new BigDecimal("150000.50"))).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.of(persona));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResultadoFilaCargue resultado = service.procesarFila(
                new CargueMasivoFila(3, "3001234567", "Ana", "Perez", "B-002", "150000.50")
        );

        assertThat(resultado.personaCreada()).isFalse();
        assertThat(resultado.boletaCreada()).isTrue();
    }

    @Test
    void rechazaBoletaDuplicadaConElMismoValor() {
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("12", new BigDecimal("100000.00"))).thenReturn(true);

        assertThatThrownBy(() -> service.procesarFila(
                new CargueMasivoFila(2, "3001234567", "Ana", "Perez", "12", "100000")
        ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("12")
                .hasMessageContaining("100000");
    }

    @Test
    void permiteMismoNumeroBoletaConValorDiferente() {
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("12", new BigDecimal("500000.00"))).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.empty());
        when(personaRepository.saveAndFlush(any(Persona.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResultadoFilaCargue resultado = service.procesarFila(
                new CargueMasivoFila(2, "3001234567", "Ana", "Perez", "12", "500000")
        );

        assertThat(resultado.boletaCreada()).isTrue();
        ArgumentCaptor<Boleta> boletaCaptor = ArgumentCaptor.forClass(Boleta.class);
        verify(boletaRepository).saveAndFlush(boletaCaptor.capture());
        assertThat(boletaCaptor.getValue().getNumeroBoleta()).isEqualTo("12");
        assertThat(boletaCaptor.getValue().getValorBoleta()).isEqualByComparingTo(new BigDecimal("500000"));
    }

    @Test
    void convierteViolacionUniqueDeBaseDeDatosEnErrorClaro() {
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("12", new BigDecimal("100000.00"))).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.empty());
        when(personaRepository.saveAndFlush(any(Persona.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenThrow(
                new org.springframework.dao.DataIntegrityViolationException(
                        "ERROR: duplicate key value violates unique constraint \"uk_boletas_numero_valor\""
                )
        );

        assertThatThrownBy(() -> service.procesarFila(
                new CargueMasivoFila(2, "3001234567", "Ana", "Perez", "12", "100000")
        ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Ya existe una boleta")
                .hasMessageContaining("12");
    }

    @Test
    void convierteViolacionUniqueAntiguaPorNumeroEnErrorClaro() {
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("12", new BigDecimal("500000.00"))).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.empty());
        when(personaRepository.saveAndFlush(any(Persona.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenThrow(
                new org.springframework.dao.DataIntegrityViolationException(
                        "ERROR: duplicate key value violates unique constraint \"uk_boletas_numero_boleta\""
                )
        );

        assertThatThrownBy(() -> service.procesarFila(
                new CargueMasivoFila(2, "3001234567", "Ana", "Perez", "12", "500000")
        ))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("El numero de boleta ya existe: 12");
    }

    @Test
    void aceptaApellidoVacio() {
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("B-010", new BigDecimal("100000.00"))).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.empty());
        when(personaRepository.saveAndFlush(any(Persona.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResultadoFilaCargue resultado = service.procesarFila(
                new CargueMasivoFila(2, "3001234567", "Ana", "  ", "B-010", "100000")
        );

        assertThat(resultado.personaCreada()).isTrue();
        ArgumentCaptor<Persona> personaCaptor = ArgumentCaptor.forClass(Persona.class);
        verify(personaRepository).saveAndFlush(personaCaptor.capture());
        assertThat(personaCaptor.getValue().getApellido()).isEmpty();
        assertThat(personaCaptor.getValue().getNombre()).isEqualTo("Ana");
    }

    @Test
    void rechazaCelularInvalido() {
        assertThatThrownBy(() -> service.procesarFila(
                new CargueMasivoFila(2, "12345", "Ana", "Perez", "B-001", "100000")
        )).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void conservaCerosALaIzquierdaEnNumeroBoleta() {
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("00", new BigDecimal("100000.00"))).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.empty());
        when(personaRepository.saveAndFlush(any(Persona.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.procesarFila(new CargueMasivoFila(2, "3001234567", "Ana", "Perez", "00", "100000"));

        ArgumentCaptor<Boleta> boletaCaptor = ArgumentCaptor.forClass(Boleta.class);
        verify(boletaRepository).saveAndFlush(boletaCaptor.capture());
        assertThat(boletaCaptor.getValue().getNumeroBoleta()).isEqualTo("00");
    }

    @Test
    void completaCeroIzquierdaCuandoExcelEnviaUnDigito() {
        when(boletaRepository.existsByNumeroBoletaAndValorBoleta("01", new BigDecimal("100000.00"))).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.empty());
        when(personaRepository.saveAndFlush(any(Persona.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.procesarFila(new CargueMasivoFila(2, "3001234567", "Ana", "Perez", "1", "100000"));

        ArgumentCaptor<Boleta> boletaCaptor = ArgumentCaptor.forClass(Boleta.class);
        verify(boletaRepository).saveAndFlush(boletaCaptor.capture());
        assertThat(boletaCaptor.getValue().getNumeroBoleta()).isEqualTo("01");
    }
}
