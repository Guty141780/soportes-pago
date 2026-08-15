package com.soportespagos.service;

import com.soportespagos.dto.BoletaResumenResponse;
import com.soportespagos.dto.ConsultaSoportesResponse;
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
import com.soportespagos.util.NumeroCelularColombia;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class SoporteService {

    private final PersonaRepository personaRepository;
    private final BoletaRepository boletaRepository;
    private final SoporteRepository soporteRepository;
    private final StorageService storageService;
    private final SoporteMapper soporteMapper;
    private final RifaPagoService rifaPagoService;

    public SoporteService(
            PersonaRepository personaRepository,
            BoletaRepository boletaRepository,
            SoporteRepository soporteRepository,
            StorageService storageService,
            SoporteMapper soporteMapper,
            RifaPagoService rifaPagoService
    ) {
        this.personaRepository = personaRepository;
        this.boletaRepository = boletaRepository;
        this.soporteRepository = soporteRepository;
        this.storageService = storageService;
        this.soporteMapper = soporteMapper;
        this.rifaPagoService = rifaPagoService;
    }

    @Transactional(readOnly = true)
    public ConsultaSoportesResponse consultarPorNumeroCelular(String numeroCelular) {
        Persona persona = buscarPersonaPorNumeroCelular(numeroCelular);
        List<BoletaResumenResponse> boletas = boletaRepository.findByPersonaOrderByNumeroBoletaAsc(persona)
                .stream()
                .map(this::construirBoletaResumen)
                .toList();
        return construirConsultaResponse(persona, boletas);
    }

    @Transactional
    public SoporteResponse cargarSoporte(
            String numeroCelular,
            Long idBoleta,
            MultipartFile archivo,
            BigDecimal valorAbonado
    ) {
        Persona persona = buscarPersonaPorNumeroCelularConBloqueo(numeroCelular);
        validarPersonaActiva(persona);
        Boleta boleta = buscarBoletaConBloqueo(idBoleta);
        validarBoletaDePersona(boleta, persona);
        validarBoletaActiva(boleta);
        rifaPagoService.validarNoSuperaValorBoleta(boleta, valorAbonado);

        StoredFile storedFile = storageService.store(archivo);
        try {
            Soporte soporte = crearSoportePendiente(persona, boleta, storedFile, valorAbonado);
            Soporte guardado = soporteRepository.saveAndFlush(soporte);
            return soporteMapper.toResponse(guardado);
        } catch (RuntimeException exception) {
            storageService.deleteIfExists(storedFile);
            throw exception;
        }
    }

    private Boleta buscarBoletaConBloqueo(Long idBoleta) {
        if (idBoleta == null) {
            throw new ReglaNegocioException("BOLETA_REQUERIDA", "La boleta es obligatoria");
        }
        return boletaRepository.findByIdForUpdate(idBoleta)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "BOLETA_NO_ENCONTRADA",
                        "La boleta indicada no existe"
                ));
    }

    private Persona buscarPersonaPorNumeroCelular(String numeroCelular) {
        String celular = NumeroCelularColombia.normalizar(numeroCelular);
        return personaRepository.findByNumeroCelular(celular)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "PERSONA_NO_ENCONTRADA",
                        "No existe una persona asociada al numero de celular indicado"
                ));
    }

    private Persona buscarPersonaPorNumeroCelularConBloqueo(String numeroCelular) {
        String celular = NumeroCelularColombia.normalizar(numeroCelular);
        return personaRepository.findByNumeroCelularForUpdate(celular)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "PERSONA_NO_ENCONTRADA",
                        "No existe una persona asociada al numero de celular indicado"
                ));
    }

    private void validarPersonaActiva(Persona persona) {
        if (persona.getEstado() != EstadoPersona.ACTIVO) {
            throw new ReglaNegocioException("PERSONA_INACTIVA", "La persona no esta activa");
        }
    }

    private void validarBoletaDePersona(Boleta boleta, Persona persona) {
        if (boleta.getPersona() == null || !boleta.getPersona().getId().equals(persona.getId())) {
            throw new ReglaNegocioException("BOLETA_NO_PERTENECE_PERSONA", "La boleta no pertenece a la persona consultada");
        }
    }

    private void validarBoletaActiva(Boleta boleta) {
        if (boleta.getEstado() != EstadoBoleta.ACTIVA) {
            throw new ReglaNegocioException("BOLETA_INACTIVA", "La boleta no esta activa");
        }
    }

    private Soporte crearSoportePendiente(Persona persona, Boleta boleta, StoredFile storedFile, BigDecimal valorAbonado) {
        LocalDateTime now = LocalDateTime.now();
        Soporte soporte = new Soporte();
        soporte.setPersona(persona);
        soporte.setBoleta(boleta);
        soporte.setNombreArchivo(storedFile.nombreArchivo());
        soporte.setNombreOriginal(storedFile.nombreOriginal());
        soporte.setRutaStorage(storedFile.rutaStorage());
        soporte.setTipoArchivo(storedFile.tipoArchivo());
        soporte.setTamanoBytes(storedFile.tamanoBytes());
        soporte.setValorAbonado(valorAbonado);
        soporte.setEstado(EstadoSoporte.PENDIENTE);
        soporte.setFechaSubida(now);
        soporte.setCreatedAt(now);
        soporte.setUpdatedAt(now);
        return soporte;
    }

    private BoletaResumenResponse construirBoletaResumen(Boleta boleta) {
        List<SoporteResponse> soportes = soporteRepository.findByBoletaOrderByFechaSubidaDesc(boleta)
                .stream()
                .map(soporteMapper::toResponse)
                .toList();
        RifaPagoResumen resumen = rifaPagoService.calcularResumen(boleta);
        return new BoletaResumenResponse(
                boleta.getId(),
                boleta.getNumeroBoleta(),
                boleta.getEstado(),
                resumen.valorBoleta(),
                resumen.valorAprobado(),
                resumen.valorPendienteRevision(),
                resumen.saldoRestante(),
                resumen.estadoPago(),
                soportes
        );
    }

    private ConsultaSoportesResponse construirConsultaResponse(
            Persona persona,
            List<BoletaResumenResponse> boletas
    ) {
        return new ConsultaSoportesResponse(
                persona.getNumeroCelular(),
                persona.getNombre(),
                persona.getApellido(),
                boletas
        );
    }
}
