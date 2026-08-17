package com.soportespagos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.soportespagos.config.IpAddressResolver;
import com.soportespagos.dto.AdminSoporteResponse;
import com.soportespagos.dto.EstadoPago;
import com.soportespagos.dto.RechazarSoporteRequest;
import com.soportespagos.entity.AccionAuditoria;
import com.soportespagos.entity.Administrador;
import com.soportespagos.entity.Auditoria;
import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.EstadoAdministrador;
import com.soportespagos.entity.EstadoSoporte;
import com.soportespagos.entity.Persona;
import com.soportespagos.entity.Soporte;
import com.soportespagos.exception.ArchivoInvalidoException;
import com.soportespagos.exception.RecursoNoEncontradoException;
import com.soportespagos.exception.ReglaNegocioException;
import com.soportespagos.mapper.AdminSoporteMapper;
import com.soportespagos.repository.AdministradorRepository;
import com.soportespagos.repository.AuditoriaRepository;
import com.soportespagos.repository.BoletaRepository;
import com.soportespagos.repository.SoporteRepository;
import com.soportespagos.storage.StorageService;
import com.soportespagos.storage.StoredResource;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminSoporteServiceTest {

    @Mock
    private SoporteRepository soporteRepository;

    @Mock
    private BoletaRepository boletaRepository;

    @Mock
    private AdministradorRepository administradorRepository;

    @Mock
    private AuditoriaRepository auditoriaRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private IpAddressResolver ipAddressResolver;

    @Mock
    private RifaPagoService rifaPagoService;

    @Mock
    private HttpServletRequest request;

    private AdminSoporteService adminSoporteService;

    @BeforeEach
    void setUp() {
        adminSoporteService = new AdminSoporteService(
                soporteRepository,
                boletaRepository,
                administradorRepository,
                auditoriaRepository,
                storageService,
                new AdminSoporteMapper(),
                ipAddressResolver,
                rifaPagoService
        );
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "admin",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        ));
        Administrador administrador = administradorActivo();
        Boleta boleta = boleta();
        when(administradorRepository.findByUsuario("admin")).thenReturn(Optional.of(administrador));
        when(rifaPagoService.calcularResumen(any(Boleta.class))).thenReturn(resumen());
        when(rifaPagoService.validarNoSuperaValorBoleta(any(Boleta.class), any())).thenReturn(resumen());
        when(boletaRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(boleta));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listaSoportesOrdenados() {
        Soporte soporte = soportePendiente();
        Boleta boleta = boleta();
        when(boleta.getSoportes()).thenReturn(List.of(soporte));
        when(boletaRepository.findAllWithPersonaAndSoportes()).thenReturn(List.of(boleta));
        when(soporteRepository.findByBoletaIsNullOrderByFechaSubidaDesc()).thenReturn(List.of());

        List<AdminSoporteResponse> response = adminSoporteService.listar(null);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).estado()).isEqualTo(EstadoSoporte.PENDIENTE);
        assertThat(response.get(0).numeroBoleta()).isEqualTo("B-001");
    }

    @Test
    void listaSoportesSinBoletaSinRomper() {
        Soporte soporte = soportePendiente();
        soporte.setBoleta(null);
        when(boletaRepository.findAllWithPersonaAndSoportes()).thenReturn(List.of());
        when(soporteRepository.findByBoletaIsNullOrderByFechaSubidaDesc()).thenReturn(List.of(soporte));

        List<AdminSoporteResponse> response = adminSoporteService.listar(null);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).idBoleta()).isNull();
        assertThat(response.get(0).numeroBoleta()).isNull();
        assertThat(response.get(0).saldoRestante()).isNull();
    }

    @Test
    void listarTodosIncluyeBoletasSinSoportes() {
        Boleta boletaSinSoporte = boleta();
        when(boletaSinSoporte.getSoportes()).thenReturn(List.of());
        when(boletaRepository.findAllWithPersonaAndSoportes()).thenReturn(List.of(boletaSinSoporte));
        when(soporteRepository.findByBoletaIsNullOrderByFechaSubidaDesc()).thenReturn(List.of());

        List<AdminSoporteResponse> response = adminSoporteService.listar(null);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).id()).isNull();
        assertThat(response.get(0).numeroBoleta()).isEqualTo("B-001");
        assertThat(response.get(0).nombreOriginal()).isNull();
    }

    @Test
    void exportacionIncluyeBoletasSinSoportes() {
        Boleta boletaSinSoporte = boleta();
        when(boletaSinSoporte.getSoportes()).thenReturn(List.of());
        when(boletaRepository.findAllWithPersonaAndSoportes()).thenReturn(List.of(boletaSinSoporte));
        when(soporteRepository.findByBoletaIsNullOrderByFechaSubidaDesc()).thenReturn(List.of());

        List<AdminSoporteResponse> response = adminSoporteService.listarParaExcel();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).id()).isNull();
        assertThat(response.get(0).numeroBoleta()).isEqualTo("B-001");
        assertThat(response.get(0).nombreOriginal()).isNull();
        assertThat(response.get(0).estado()).isNull();
        assertThat(response.get(0).valorBoleta()).isEqualByComparingTo(new BigDecimal("100000.00"));
    }

    @Test
    void exportacionIncluyeSoportesDeBoletaYSoportesSinBoleta() {
        Boleta boletaConSoporte = boleta();
        Soporte soporteDeBoleta = soportePendiente();
        when(boletaConSoporte.getSoportes()).thenReturn(List.of(soporteDeBoleta));
        Soporte soporteSinBoleta = soportePendiente();
        soporteSinBoleta.setBoleta(null);
        when(boletaRepository.findAllWithPersonaAndSoportes()).thenReturn(List.of(boletaConSoporte));
        when(soporteRepository.findByBoletaIsNullOrderByFechaSubidaDesc()).thenReturn(List.of(soporteSinBoleta));

        List<AdminSoporteResponse> response = adminSoporteService.listarParaExcel();

        assertThat(response).hasSize(2);
        assertThat(response.get(0).numeroBoleta()).isEqualTo("B-001");
        assertThat(response.get(0).nombreOriginal()).isEqualTo("soporte.pdf");
        assertThat(response.get(1).idBoleta()).isNull();
        assertThat(response.get(1).numeroBoleta()).isNull();
    }

    @Test
    void filtraSoportesPorPendiente() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findByEstadoOrderByFechaSubidaDesc(EstadoSoporte.PENDIENTE))
                .thenReturn(List.of(soporte));

        List<AdminSoporteResponse> response = adminSoporteService.listar(EstadoSoporte.PENDIENTE);

        assertThat(response).hasSize(1);
        verify(soporteRepository).findByEstadoOrderByFechaSubidaDesc(EstadoSoporte.PENDIENTE);
    }

    @Test
    void obtieneSoportePorId() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findById(1L)).thenReturn(Optional.of(soporte));

        AdminSoporteResponse response = adminSoporteService.obtener(1L);

        assertThat(response.persona().numeroCelular()).isEqualTo("3001234567");
        assertThat(response.nombreOriginal()).isEqualTo("soporte.pdf");
        assertThat(response.numeroBoleta()).isEqualTo("B-001");
    }

    @Test
    void visualizaPdf() {
        Soporte soporte = soportePendiente();
        StoredResource storedResource = new StoredResource(
                new ByteArrayResource("%PDF-1.4".getBytes()),
                "application/pdf",
                "soporte.pdf"
        );
        when(soporteRepository.findById(1L)).thenReturn(Optional.of(soporte));
        when(storageService.loadAsResource("/storage/soporte.pdf", "soporte.pdf", "application/pdf"))
                .thenReturn(storedResource);

        StoredResource response = adminSoporteService.obtenerArchivo(1L);

        assertThat(response.contentType()).isEqualTo("application/pdf");
        assertThat(response.filename()).isEqualTo("soporte.pdf");
    }

    @Test
    void archivoInexistenteDevuelveErrorControlado() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findById(1L)).thenReturn(Optional.of(soporte));
        when(storageService.loadAsResource(any(), any(), any()))
                .thenThrow(new RecursoNoEncontradoException("ARCHIVO_NO_ENCONTRADO", "No existe"));

        assertThatThrownBy(() -> adminSoporteService.obtenerArchivo(1L))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void intentoPathTraversalDevuelveErrorControlado() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findById(1L)).thenReturn(Optional.of(soporte));
        when(storageService.loadAsResource(any(), any(), any()))
                .thenThrow(new ArchivoInvalidoException("ARCHIVO_INVALIDO", "Ruta invalida"));

        assertThatThrownBy(() -> adminSoporteService.obtenerArchivo(1L))
                .isInstanceOf(ArchivoInvalidoException.class);
    }

    @Test
    void apruebaSoportePendienteYRegistraAuditoria() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(soporte));
        when(ipAddressResolver.resolve(request)).thenReturn("127.0.0.1");
        when(soporteRepository.save(soporte)).thenReturn(soporte);

        AdminSoporteResponse response = adminSoporteService.aprobar(1L, request);

        assertThat(response.estado()).isEqualTo(EstadoSoporte.APROBADO);
        assertThat(soporte.getMotivoRechazo()).isNull();
        assertThat(soporte.getFechaRevision()).isNotNull();

        ArgumentCaptor<Auditoria> captor = ArgumentCaptor.forClass(Auditoria.class);
        verify(auditoriaRepository).save(captor.capture());
        assertThat(captor.getValue().getAccion()).isEqualTo(AccionAuditoria.APROBAR_SOPORTE);
        assertThat(captor.getValue().getIp()).isEqualTo("127.0.0.1");
    }

    @Test
    void noApruebaSoporteSinBoleta() {
        Soporte soporte = soportePendiente();
        soporte.setBoleta(null);
        when(soporteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(soporte));

        assertThatThrownBy(() -> adminSoporteService.aprobar(1L, request))
                .isInstanceOf(ReglaNegocioException.class);

        verify(auditoriaRepository, never()).save(any());
    }

    @Test
    void noApruebaSoporteAprobado() {
        Soporte soporte = soporteConEstado(EstadoSoporte.APROBADO);
        when(soporteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(soporte));

        assertThatThrownBy(() -> adminSoporteService.aprobar(1L, request))
                .isInstanceOf(ReglaNegocioException.class);

        verify(auditoriaRepository, never()).save(any());
    }

    @Test
    void noApruebaSiSuperaValorBoleta() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(soporte));
        when(rifaPagoService.validarNoSuperaValorBoleta(any(Boleta.class), any()))
                .thenThrow(new ReglaNegocioException("VALOR_ABONADO_SUPERA_SALDO", "Saldo insuficiente"));

        assertThatThrownBy(() -> adminSoporteService.aprobar(1L, request))
                .isInstanceOf(ReglaNegocioException.class);

        verify(auditoriaRepository, never()).save(any());
        verify(soporteRepository, never()).save(any());
    }

    @Test
    void rechazaSoportePendienteYRegistraAuditoria() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(soporte));
        when(ipAddressResolver.resolve(request)).thenReturn("127.0.0.1");
        when(soporteRepository.save(soporte)).thenReturn(soporte);

        AdminSoporteResponse response = adminSoporteService.rechazar(
                1L,
                new RechazarSoporteRequest("Documento ilegible"),
                request
        );

        assertThat(response.estado()).isEqualTo(EstadoSoporte.RECHAZADO);
        assertThat(soporte.getMotivoRechazo()).isEqualTo("Documento ilegible");

        ArgumentCaptor<Auditoria> captor = ArgumentCaptor.forClass(Auditoria.class);
        verify(auditoriaRepository).save(captor.capture());
        assertThat(captor.getValue().getAccion()).isEqualTo(AccionAuditoria.RECHAZAR_SOPORTE);
        assertThat(captor.getValue().getDetalle()).isEqualTo("Documento ilegible");
    }

    @Test
    void rechazarSinMotivoDevuelveError() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(soporte));

        assertThatThrownBy(() -> adminSoporteService.rechazar(1L, new RechazarSoporteRequest(" "), request))
                .isInstanceOf(ReglaNegocioException.class);

        verify(auditoriaRepository, never()).save(any());
    }

    @Test
    void noModificaSoporteYaRevisado() {
        Soporte soporte = soportePendiente();
        soporte.setFechaRevision(LocalDateTime.now());
        when(soporteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(soporte));

        assertThatThrownBy(() -> adminSoporteService.aprobar(1L, request))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void propagaErrorDeAuditoriaParaRollbackTransaccional() {
        Soporte soporte = soportePendiente();
        when(soporteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(soporte));
        when(auditoriaRepository.save(any())).thenThrow(new RuntimeException("audit failed"));

        assertThatThrownBy(() -> adminSoporteService.aprobar(1L, request))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("audit failed");

        verify(soporteRepository, never()).save(any());
    }

    private Administrador administradorActivo() {
        Administrador administrador = mock(Administrador.class);
        when(administrador.getId()).thenReturn(1L);
        when(administrador.getUsuario()).thenReturn("admin");
        when(administrador.getEstado()).thenReturn(EstadoAdministrador.ACTIVO);
        return administrador;
    }

    private Persona persona() {
        Persona persona = mock(Persona.class);
        when(persona.getId()).thenReturn(1L);
        when(persona.getNumeroCelular()).thenReturn("3001234567");
        when(persona.getNombre()).thenReturn("Ana");
        when(persona.getApellido()).thenReturn("Perez");
        return persona;
    }

    private Boleta boleta() {
        Persona persona = persona();
        Boleta boleta = mock(Boleta.class);
        when(boleta.getId()).thenReturn(10L);
        when(boleta.getNumeroBoleta()).thenReturn("B-001");
        when(boleta.getPersona()).thenReturn(persona);
        return boleta;
    }

    private Soporte soportePendiente() {
        Soporte soporte = soporteConEstado(EstadoSoporte.PENDIENTE);
        soporte.setFechaRevision(null);
        soporte.setAdministradorRevision(null);
        return soporte;
    }

    private Soporte soporteConEstado(EstadoSoporte estado) {
        LocalDateTime now = LocalDateTime.now();
        Soporte soporte = new Soporte();
        soporte.setPersona(persona());
        soporte.setBoleta(boleta());
        soporte.setNombreOriginal("soporte.pdf");
        soporte.setNombreArchivo("uuid.pdf");
        soporte.setRutaStorage("/storage/soporte.pdf");
        soporte.setTipoArchivo("application/pdf");
        soporte.setTamanoBytes(100L);
        soporte.setValorAbonado(new BigDecimal("30000.00"));
        soporte.setEstado(estado);
        soporte.setFechaSubida(now);
        soporte.setCreatedAt(now);
        soporte.setUpdatedAt(now);
        return soporte;
    }

    private RifaPagoResumen resumen() {
        return new RifaPagoResumen(
                new BigDecimal("100000.00"),
                new BigDecimal("30000.00"),
                new BigDecimal("30000.00"),
                new BigDecimal("70000.00"),
                EstadoPago.PENDIENTE
        );
    }
}
