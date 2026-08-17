package com.soportespagos.service;

import com.soportespagos.config.IpAddressResolver;
import com.soportespagos.dto.AdminSoporteResponse;
import com.soportespagos.dto.RechazarSoporteRequest;
import com.soportespagos.entity.AccionAuditoria;
import com.soportespagos.entity.Administrador;
import com.soportespagos.entity.Auditoria;
import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.EstadoAdministrador;
import com.soportespagos.entity.EstadoSoporte;
import com.soportespagos.entity.Soporte;
import com.soportespagos.exception.AccesoNoAutorizadoException;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AdminSoporteService {

    private final SoporteRepository soporteRepository;
    private final BoletaRepository boletaRepository;
    private final AdministradorRepository administradorRepository;
    private final AuditoriaRepository auditoriaRepository;
    private final StorageService storageService;
    private final AdminSoporteMapper adminSoporteMapper;
    private final IpAddressResolver ipAddressResolver;
    private final RifaPagoService rifaPagoService;

    public AdminSoporteService(
            SoporteRepository soporteRepository,
            BoletaRepository boletaRepository,
            AdministradorRepository administradorRepository,
            AuditoriaRepository auditoriaRepository,
            StorageService storageService,
            AdminSoporteMapper adminSoporteMapper,
            IpAddressResolver ipAddressResolver,
            RifaPagoService rifaPagoService
    ) {
        this.soporteRepository = soporteRepository;
        this.boletaRepository = boletaRepository;
        this.administradorRepository = administradorRepository;
        this.auditoriaRepository = auditoriaRepository;
        this.storageService = storageService;
        this.adminSoporteMapper = adminSoporteMapper;
        this.ipAddressResolver = ipAddressResolver;
        this.rifaPagoService = rifaPagoService;
    }

    @Transactional(readOnly = true)
    public List<AdminSoporteResponse> listar(EstadoSoporte estado) {
        if (estado == null) {
            return listarParaExcel();
        }
        validarAdministradorAutenticado();
        return soporteRepository.findByEstadoOrderByFechaSubidaDesc(estado).stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminSoporteResponse> listarParaExcel() {
        validarAdministradorAutenticado();
        List<AdminSoporteResponse> filas = new ArrayList<>();
        List<Boleta> boletas = new ArrayList<>(boletaRepository.findAllWithPersonaAndSoportes());
        boletas.sort(Comparator
                .comparing(Boleta::getNumeroBoleta, Comparator.nullsLast(String::compareToIgnoreCase))
                .thenComparing(Boleta::getValorBoleta, Comparator.nullsLast(Comparator.naturalOrder())));
        for (Boleta boleta : boletas) {
            RifaPagoResumen resumen = rifaPagoService.calcularResumen(boleta);
            List<Soporte> soportes = boleta.getSoportes() == null ? List.of() : boleta.getSoportes();
            if (soportes.isEmpty()) {
                filas.add(adminSoporteMapper.toResponseSinSoporte(boleta, resumen));
                continue;
            }
            soportes.stream()
                    .sorted(Comparator.comparing(
                            Soporte::getFechaSubida,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ).reversed())
                    .map(soporte -> adminSoporteMapper.toResponse(soporte, resumen))
                    .forEach(filas::add);
        }
        soporteRepository.findByBoletaIsNullOrderByFechaSubidaDesc().stream()
                .map(soporte -> adminSoporteMapper.toResponse(soporte, null))
                .forEach(filas::add);
        return filas;
    }

    @Transactional(readOnly = true)
    public AdminSoporteResponse obtener(Long id) {
        validarAdministradorAutenticado();
        return toAdminResponse(buscarSoporte(id));
    }

    @Transactional(readOnly = true)
    public StoredResource obtenerArchivo(Long id) {
        validarAdministradorAutenticado();
        Soporte soporte = buscarSoporte(id);
        return storageService.loadAsResource(
                soporte.getRutaStorage(),
                soporte.getNombreOriginal(),
                soporte.getTipoArchivo()
        );
    }

    @Transactional
    public AdminSoporteResponse aprobar(Long id, HttpServletRequest request) {
        Administrador administrador = validarAdministradorAutenticado();
        Soporte soporte = buscarSoporteConBloqueo(id);
        validarSoportePendiente(soporte);
        Boleta boleta = bloquearBoletaDelSoporte(soporte);
        rifaPagoService.validarNoSuperaValorBoleta(boleta, soporte.getValorAbonado());

        LocalDateTime now = LocalDateTime.now();
        soporte.setEstado(EstadoSoporte.APROBADO);
        soporte.setFechaRevision(now);
        soporte.setAdministradorRevision(administrador);
        soporte.setMotivoRechazo(null);
        soporte.setUpdatedAt(now);

        registrarAuditoria(soporte, administrador, AccionAuditoria.APROBAR_SOPORTE, request, null);
        return toAdminResponse(soporteRepository.save(soporte));
    }

    @Transactional
    public AdminSoporteResponse rechazar(Long id, RechazarSoporteRequest requestBody, HttpServletRequest request) {
        Administrador administrador = validarAdministradorAutenticado();
        Soporte soporte = buscarSoporteConBloqueo(id);
        validarSoportePendiente(soporte);
        if (requestBody == null || !StringUtils.hasText(requestBody.motivo())) {
            throw new ReglaNegocioException("MOTIVO_RECHAZO_REQUERIDO", "El motivo de rechazo es obligatorio");
        }

        LocalDateTime now = LocalDateTime.now();
        soporte.setEstado(EstadoSoporte.RECHAZADO);
        soporte.setFechaRevision(now);
        soporte.setAdministradorRevision(administrador);
        soporte.setMotivoRechazo(requestBody.motivo().trim());
        soporte.setUpdatedAt(now);

        registrarAuditoria(
                soporte,
                administrador,
                AccionAuditoria.RECHAZAR_SOPORTE,
                request,
                requestBody.motivo().trim()
        );
        return toAdminResponse(soporteRepository.save(soporte));
    }

    private Soporte buscarSoporte(Long id) {
        return soporteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "SOPORTE_NO_ENCONTRADO",
                        "El soporte solicitado no existe"
                ));
    }

    private Soporte buscarSoporteConBloqueo(Long id) {
        return soporteRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "SOPORTE_NO_ENCONTRADO",
                        "El soporte solicitado no existe"
                ));
    }

    private Boleta bloquearBoletaDelSoporte(Soporte soporte) {
        if (soporte.getBoleta() == null) {
            throw new ReglaNegocioException(
                    "SOPORTE_SIN_BOLETA",
                    "El soporte no tiene una boleta asociada"
            );
        }
        return boletaRepository.findByIdForUpdate(soporte.getBoleta().getId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "BOLETA_NO_ENCONTRADA",
                        "No existe una boleta asociada al soporte"
                ));
    }

    private AdminSoporteResponse toAdminResponse(Soporte soporte) {
        if (soporte.getBoleta() == null) {
            return adminSoporteMapper.toResponse(soporte, null);
        }
        return adminSoporteMapper.toResponse(
                soporte,
                rifaPagoService.calcularResumen(soporte.getBoleta())
        );
    }

    private Administrador validarAdministradorAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !StringUtils.hasText(authentication.getName())) {
            throw new AccesoNoAutorizadoException("ADMIN_NO_AUTORIZADO", "Administrador no autorizado");
        }

        Administrador administrador = administradorRepository.findByUsuario(authentication.getName())
                .orElseThrow(() -> new AccesoNoAutorizadoException(
                        "ADMIN_NO_AUTORIZADO",
                        "Administrador no autorizado"
                ));

        if (administrador.getEstado() != EstadoAdministrador.ACTIVO) {
            throw new AccesoNoAutorizadoException("ADMIN_INACTIVO", "Administrador no autorizado");
        }
        return administrador;
    }

    private void validarSoportePendiente(Soporte soporte) {
        if (soporte.getEstado() != EstadoSoporte.PENDIENTE
                || soporte.getFechaRevision() != null
                || soporte.getAdministradorRevision() != null) {
            throw new ReglaNegocioException("SOPORTE_YA_REVISADO", "El soporte ya fue revisado");
        }
    }

    private void registrarAuditoria(
            Soporte soporte,
            Administrador administrador,
            AccionAuditoria accion,
            HttpServletRequest request,
            String detalle
    ) {
        Auditoria auditoria = new Auditoria();
        auditoria.setPersona(soporte.getPersona());
        auditoria.setAdministrador(administrador);
        auditoria.setSoporte(soporte);
        auditoria.setAccion(accion);
        auditoria.setIp(ipAddressResolver.resolve(request));
        auditoria.setFecha(LocalDateTime.now());
        auditoria.setDetalle(detalle);
        auditoriaRepository.save(auditoria);
    }
}
