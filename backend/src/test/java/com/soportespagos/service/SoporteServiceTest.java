package com.soportespagos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.soportespagos.dto.ConsultaSoportesResponse;
import com.soportespagos.dto.EstadoPago;
import com.soportespagos.dto.SoporteResponse;
import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.EstadoBoleta;
import com.soportespagos.entity.EstadoPersona;
import com.soportespagos.entity.EstadoSoporte;
import com.soportespagos.entity.Persona;
import com.soportespagos.entity.Soporte;
import com.soportespagos.exception.RecursoNoEncontradoException;
import com.soportespagos.exception.ReglaNegocioException;
import com.soportespagos.mapper.SoporteMapper;
import com.soportespagos.repository.BoletaRepository;
import com.soportespagos.repository.PersonaRepository;
import com.soportespagos.repository.SoporteRepository;
import com.soportespagos.storage.StorageService;
import com.soportespagos.storage.StoredFile;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SoporteServiceTest {

    @Mock
    private PersonaRepository personaRepository;

    @Mock
    private BoletaRepository boletaRepository;

    @Mock
    private SoporteRepository soporteRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private RifaPagoService rifaPagoService;

    private SoporteService soporteService;

    @BeforeEach
    void setUp() {
        soporteService = new SoporteService(
                personaRepository,
                boletaRepository,
                soporteRepository,
                storageService,
                new SoporteMapper(),
                rifaPagoService
        );
    }

    @Test
    void personaInexistenteNoPermiteCargarSoporte() {
        when(personaRepository.findByNumeroCelularForUpdate("3001234567")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> soporteService.cargarSoporte("3001234567", 10L, archivoPdf(), BigDecimal.TEN))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verifyNoInteractions(storageService, soporteRepository, boletaRepository);
    }

    @Test
    void personaInactivaNoPermiteCargarSoporte() {
        Persona persona = personaConEstado(EstadoPersona.INACTIVO);
        when(personaRepository.findByNumeroCelularForUpdate("3001234567")).thenReturn(Optional.of(persona));

        assertThatThrownBy(() -> soporteService.cargarSoporte("3001234567", 10L, archivoPdf(), BigDecimal.TEN))
                .isInstanceOf(ReglaNegocioException.class);

        verifyNoInteractions(storageService, soporteRepository, boletaRepository);
    }

    @Test
    void cargaSoportePendienteParaBoletaActiva() {
        Persona persona = personaConEstado(EstadoPersona.ACTIVO);
        when(persona.getId()).thenReturn(1L);
        Boleta boleta = boletaActiva(persona);
        StoredFile storedFile = new StoredFile(
                "uuid.pdf",
                "soporte.pdf",
                "/tmp/uuid.pdf",
                "application/pdf",
                100L
        );

        when(personaRepository.findByNumeroCelularForUpdate("3001234567")).thenReturn(Optional.of(persona));
        when(boletaRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(boleta));
        when(rifaPagoService.validarNoSuperaValorBoleta(boleta, new BigDecimal("30000.00")))
                .thenReturn(resumen());
        when(storageService.store(any())).thenReturn(storedFile);
        when(soporteRepository.saveAndFlush(any(Soporte.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SoporteResponse response = soporteService.cargarSoporte(
                "3001234567",
                10L,
                archivoPdf(),
                new BigDecimal("30000.00")
        );

        assertThat(response.nombreOriginal()).isEqualTo("soporte.pdf");
        assertThat(response.tipoArchivo()).isEqualTo("application/pdf");
        assertThat(response.tamanoBytes()).isEqualTo(100L);
        assertThat(response.valorAbonado()).isEqualByComparingTo("30000.00");
        assertThat(response.estado()).isEqualTo(EstadoSoporte.PENDIENTE);
        assertThat(response.idBoleta()).isEqualTo(10L);
        assertThat(response.numeroBoleta()).isEqualTo("B-001");
    }

    @Test
    void consultaSoportesPorCelularAgrupaPorBoleta() {
        Persona persona = mock(Persona.class);
        Boleta boleta = boletaActiva(persona);
        Soporte soporte = soporteExistente(boleta);

        when(personaRepository.findByNumeroCelular("3001234567")).thenReturn(Optional.of(persona));
        when(persona.getNumeroCelular()).thenReturn("3001234567");
        when(persona.getNombre()).thenReturn("Ana");
        when(persona.getApellido()).thenReturn("Perez");
        when(boletaRepository.findByPersonaOrderByNumeroBoletaAsc(persona)).thenReturn(List.of(boleta));
        when(soporteRepository.findByBoletaOrderByFechaSubidaDesc(boleta)).thenReturn(List.of(soporte));
        when(rifaPagoService.calcularResumen(boleta)).thenReturn(resumen());

        ConsultaSoportesResponse response = soporteService.consultarPorNumeroCelular("3001234567");

        assertThat(response.numeroCelular()).isEqualTo("3001234567");
        assertThat(response.boletas()).hasSize(1);
        assertThat(response.boletas().get(0).numeroBoleta()).isEqualTo("B-001");
        assertThat(response.boletas().get(0).valorBoleta()).isEqualByComparingTo("100000.00");
        assertThat(response.boletas().get(0).valorPendienteRevision()).isEqualByComparingTo("30000.00");
        assertThat(response.boletas().get(0).saldoRestante()).isEqualByComparingTo("100000.00");
        assertThat(response.boletas().get(0).soportes()).hasSize(1);
        assertThat(response.boletas().get(0).soportes().get(0).nombreOriginal()).isEqualTo("soporte.pdf");
    }

    private Persona personaConEstado(EstadoPersona estado) {
        Persona persona = mock(Persona.class);
        when(persona.getEstado()).thenReturn(estado);
        return persona;
    }

    private Boleta boletaActiva(Persona persona) {
        Boleta boleta = mock(Boleta.class);
        when(boleta.getId()).thenReturn(10L);
        when(boleta.getNumeroBoleta()).thenReturn("B-001");
        when(boleta.getEstado()).thenReturn(EstadoBoleta.ACTIVA);
        when(boleta.getPersona()).thenReturn(persona);
        return boleta;
    }

    private Soporte soporteExistente(Boleta boleta) {
        LocalDateTime now = LocalDateTime.now();
        Soporte soporte = new Soporte();
        soporte.setBoleta(boleta);
        soporte.setNombreOriginal("soporte.pdf");
        soporte.setTipoArchivo("application/pdf");
        soporte.setTamanoBytes(100L);
        soporte.setValorAbonado(new BigDecimal("30000.00"));
        soporte.setEstado(EstadoSoporte.PENDIENTE);
        soporte.setFechaSubida(now);
        soporte.setCreatedAt(now);
        soporte.setUpdatedAt(now);
        return soporte;
    }

    private RifaPagoResumen resumen() {
        return new RifaPagoResumen(
                new BigDecimal("100000.00"),
                BigDecimal.ZERO,
                new BigDecimal("30000.00"),
                new BigDecimal("100000.00"),
                EstadoPago.PENDIENTE
        );
    }

    private MockMultipartFile archivoPdf() {
        return new MockMultipartFile(
                "archivo",
                "soporte.pdf",
                "application/pdf",
                "%PDF-1.4 contenido".getBytes()
        );
    }
}
