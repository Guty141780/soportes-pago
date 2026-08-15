package com.soportespagos.mapper;

import com.soportespagos.dto.SoporteResponse;
import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.Soporte;
import org.springframework.stereotype.Component;

@Component
public class SoporteMapper {

    public SoporteResponse toResponse(Soporte soporte) {
        Boleta boleta = soporte.getBoleta();
        return new SoporteResponse(
                soporte.getId(),
                boleta == null ? null : boleta.getId(),
                boleta == null ? null : boleta.getNumeroBoleta(),
                soporte.getNombreOriginal(),
                soporte.getTipoArchivo(),
                soporte.getTamanoBytes(),
                soporte.getValorAbonado(),
                soporte.getEstado(),
                soporte.getMotivoRechazo(),
                soporte.getFechaSubida(),
                soporte.getFechaRevision()
        );
    }
}
