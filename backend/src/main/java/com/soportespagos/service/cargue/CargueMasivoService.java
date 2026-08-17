package com.soportespagos.service.cargue;

import com.soportespagos.config.IpAddressResolver;
import com.soportespagos.dto.CargueMasivoFilaError;
import com.soportespagos.dto.CargueMasivoResponse;
import com.soportespagos.entity.AccionAuditoria;
import com.soportespagos.entity.Administrador;
import com.soportespagos.entity.Auditoria;
import com.soportespagos.entity.EstadoAdministrador;
import com.soportespagos.exception.AccesoNoAutorizadoException;
import com.soportespagos.exception.ApiException;
import com.soportespagos.repository.AdministradorRepository;
import com.soportespagos.repository.AuditoriaRepository;
import com.soportespagos.util.UnicidadBoleta;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CargueMasivoService {

    private final CargueMasivoExcelParser parser;
    private final CargueMasivoItemService itemService;
    private final AdministradorRepository administradorRepository;
    private final AuditoriaRepository auditoriaRepository;
    private final IpAddressResolver ipAddressResolver;

    public CargueMasivoService(
            CargueMasivoExcelParser parser,
            CargueMasivoItemService itemService,
            AdministradorRepository administradorRepository,
            AuditoriaRepository auditoriaRepository,
            IpAddressResolver ipAddressResolver
    ) {
        this.parser = parser;
        this.itemService = itemService;
        this.administradorRepository = administradorRepository;
        this.auditoriaRepository = auditoriaRepository;
        this.ipAddressResolver = ipAddressResolver;
    }

    public byte[] generarPlantilla() {
        String xml = String.join("",
                "<?xml version=\"1.0\"?>",
                "<?mso-application progid=\"Excel.Sheet\"?>",
                "<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\"",
                " xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\">",
                "<Worksheet ss:Name=\"cargue\"><Table>",
                "<Row>",
                "<Cell><Data ss:Type=\"String\">numero_celular</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">nombre</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">apellido</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">numero_boleta</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">valor_boleta</Data></Cell>",
                "</Row>",
                "<Row>",
                "<Cell><Data ss:Type=\"String\">3001234567</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">Ana</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">Perez</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">B-001</Data></Cell>",
                "<Cell><Data ss:Type=\"Number\">100000</Data></Cell>",
                "</Row>",
                "</Table></Worksheet></Workbook>"
        );
        return xml.getBytes(StandardCharsets.UTF_8);
    }

    public CargueMasivoResponse cargar(MultipartFile archivo, HttpServletRequest request) {
        Administrador administrador = validarAdministradorAutenticado();
        List<CargueMasivoFila> filas = parser.parse(archivo);

        int personasCreadas = 0;
        int personasReutilizadas = 0;
        int boletasCreadas = 0;
        List<CargueMasivoFilaError> errores = new ArrayList<>();
        Set<String> boletasEnArchivo = new HashSet<>();

        for (CargueMasivoFila fila : filas) {
            String numeroCelular = fila.numeroCelular() == null ? "" : fila.numeroCelular().trim();
            String numeroBoleta = fila.numeroBoleta() == null ? "" : fila.numeroBoleta().trim();
            String claveUnicidad = itemService.claveUnicidadValida(fila);
            if (claveUnicidad != null && !boletasEnArchivo.add(claveUnicidad)) {
                errores.add(new CargueMasivoFilaError(
                        fila.numeroFila(),
                        numeroCelular,
                        numeroBoleta,
                        UnicidadBoleta.mensajeDuplicadaEnArchivoDesdeClave(claveUnicidad)
                ));
                continue;
            }

            try {
                ResultadoFilaCargue resultado = itemService.procesarFila(fila);
                if (resultado.personaCreada()) {
                    personasCreadas++;
                } else {
                    personasReutilizadas++;
                }
                if (resultado.boletaCreada()) {
                    boletasCreadas++;
                }
            } catch (ApiException exception) {
                errores.add(new CargueMasivoFilaError(
                        fila.numeroFila(),
                        fila.numeroCelular(),
                        fila.numeroBoleta(),
                        exception.getMessage()
                ));
            } catch (DataIntegrityViolationException exception) {
                String mensaje = UnicidadBoleta.esViolacion(exception) && claveUnicidad != null
                        ? UnicidadBoleta.mensajeDuplicadaDesdeClave(claveUnicidad)
                        : "No fue posible procesar la fila";
                errores.add(new CargueMasivoFilaError(
                        fila.numeroFila(),
                        fila.numeroCelular(),
                        fila.numeroBoleta(),
                        mensaje
                ));
            } catch (RuntimeException exception) {
                errores.add(new CargueMasivoFilaError(
                        fila.numeroFila(),
                        fila.numeroCelular(),
                        fila.numeroBoleta(),
                        "No fue posible procesar la fila"
                ));
            }
        }

        CargueMasivoResponse response = new CargueMasivoResponse(
                filas.size(),
                personasCreadas,
                personasReutilizadas,
                boletasCreadas,
                errores.size(),
                errores
        );
        registrarAuditoria(administrador, request, response);
        return response;
    }

    private void registrarAuditoria(
            Administrador administrador,
            HttpServletRequest request,
            CargueMasivoResponse response
    ) {
        Auditoria auditoria = new Auditoria();
        auditoria.setAdministrador(administrador);
        auditoria.setAccion(AccionAuditoria.CARGUE_MASIVO);
        auditoria.setIp(ipAddressResolver.resolve(request));
        auditoria.setFecha(LocalDateTime.now());
        auditoria.setDetalle(
                "filas=" + response.filasProcesadas()
                        + "; personasCreadas=" + response.personasCreadas()
                        + "; personasReutilizadas=" + response.personasReutilizadas()
                        + "; boletasCreadas=" + response.boletasCreadas()
                        + "; errores=" + response.filasConError()
        );
        auditoriaRepository.save(auditoria);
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
}
