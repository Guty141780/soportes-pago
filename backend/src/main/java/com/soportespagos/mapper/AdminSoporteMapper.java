package com.soportespagos.mapper;

import com.soportespagos.dto.AdminSoporteResponse;
import com.soportespagos.dto.AdministradorResumenResponse;
import com.soportespagos.dto.PersonaResumenResponse;
import com.soportespagos.entity.Administrador;
import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.Persona;
import com.soportespagos.entity.Soporte;
import com.soportespagos.service.RifaPagoResumen;
import org.springframework.stereotype.Component;

@Component
public class AdminSoporteMapper {

    public AdminSoporteResponse toResponse(Soporte soporte, RifaPagoResumen resumen) {
        Boleta boleta = soporte.getBoleta();
        return new AdminSoporteResponse(
                soporte.getId(),
                toPersonaResumen(soporte.getPersona()),
                soporte.getNombreOriginal(),
                soporte.getTipoArchivo(),
                soporte.getTamanoBytes(),
                soporte.getValorAbonado(),
                soporte.getEstado(),
                soporte.getMotivoRechazo(),
                soporte.getFechaSubida(),
                soporte.getFechaRevision(),
                toAdministradorResumen(soporte.getAdministradorRevision()),
                boleta == null ? null : boleta.getId(),
                boleta == null ? null : boleta.getNumeroBoleta(),
                resumen == null ? null : resumen.valorBoleta(),
                resumen == null ? null : resumen.valorAprobado(),
                resumen == null ? null : resumen.valorPendienteRevision(),
                resumen == null ? null : resumen.saldoRestante(),
                resumen == null ? null : resumen.estadoPago()
        );
    }

    public AdminSoporteResponse toResponseSinSoporte(Boleta boleta, RifaPagoResumen resumen) {
        return new AdminSoporteResponse(
                null,
                toPersonaResumen(boleta.getPersona()),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                boleta.getId(),
                boleta.getNumeroBoleta(),
                resumen == null ? null : resumen.valorBoleta(),
                resumen == null ? null : resumen.valorAprobado(),
                resumen == null ? null : resumen.valorPendienteRevision(),
                resumen == null ? null : resumen.saldoRestante(),
                resumen == null ? null : resumen.estadoPago()
        );
    }

    private PersonaResumenResponse toPersonaResumen(Persona persona) {
        if (persona == null) {
            return null;
        }
        return new PersonaResumenResponse(
                persona.getId(),
                persona.getNumeroCelular(),
                persona.getNombre(),
                persona.getApellido()
        );
    }

    private AdministradorResumenResponse toAdministradorResumen(Administrador administrador) {
        if (administrador == null) {
            return null;
        }
        return new AdministradorResumenResponse(
                administrador.getId(),
                administrador.getUsuario()
        );
    }
}
