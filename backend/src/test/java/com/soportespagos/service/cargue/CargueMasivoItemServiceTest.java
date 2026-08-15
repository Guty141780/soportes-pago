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
        when(boletaRepository.existsByNumeroBoleta("B-001")).thenReturn(false);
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
        when(boletaRepository.existsByNumeroBoleta("B-002")).thenReturn(false);
        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.of(persona));
        when(boletaRepository.saveAndFlush(any(Boleta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResultadoFilaCargue resultado = service.procesarFila(
                new CargueMasivoFila(3, "3001234567", "Ana", "Perez", "B-002", "150000.50")
        );

        assertThat(resultado.personaCreada()).isFalse();
        assertThat(resultado.boletaCreada()).isTrue();
    }

    @Test
    void rechazaBoletaDuplicada() {
        when(boletaRepository.existsByNumeroBoleta("B-001")).thenReturn(true);

        assertThatThrownBy(() -> service.procesarFila(
                new CargueMasivoFila(2, "3001234567", "Ana", "Perez", "B-001", "100000")
        )).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void rechazaCelularInvalido() {
        assertThatThrownBy(() -> service.procesarFila(
                new CargueMasivoFila(2, "12345", "Ana", "Perez", "B-001", "100000")
        )).isInstanceOf(ReglaNegocioException.class);
    }
}
