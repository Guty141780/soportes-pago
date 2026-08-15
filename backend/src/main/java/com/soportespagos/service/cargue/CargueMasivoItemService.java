package com.soportespagos.service.cargue;

import com.soportespagos.entity.Boleta;
import com.soportespagos.entity.EstadoBoleta;
import com.soportespagos.entity.EstadoPersona;
import com.soportespagos.entity.Persona;
import com.soportespagos.exception.ReglaNegocioException;
import com.soportespagos.repository.BoletaRepository;
import com.soportespagos.repository.PersonaRepository;
import com.soportespagos.util.NumeroCelularColombia;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CargueMasivoItemService {

    private final PersonaRepository personaRepository;
    private final BoletaRepository boletaRepository;

    public CargueMasivoItemService(PersonaRepository personaRepository, BoletaRepository boletaRepository) {
        this.personaRepository = personaRepository;
        this.boletaRepository = boletaRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ResultadoFilaCargue procesarFila(CargueMasivoFila fila) {
        String numeroCelular = NumeroCelularColombia.normalizar(fila.numeroCelular());
        String nombre = normalizarTexto(fila.nombre(), "nombre");
        String apellido = normalizarTexto(fila.apellido(), "apellido");
        String numeroBoleta = normalizarNumeroBoleta(fila.numeroBoleta());
        BigDecimal valorBoleta = normalizarValorBoleta(fila.valorBoleta());

        if (boletaRepository.existsByNumeroBoleta(numeroBoleta)) {
            throw new ReglaNegocioException(
                    "BOLETA_DUPLICADA",
                    "El numero de boleta ya existe: " + numeroBoleta
            );
        }

        boolean personaCreada = false;
        Persona persona = personaRepository.findByNumeroCelular(numeroCelular).orElse(null);
        if (persona == null) {
            persona = crearPersona(numeroCelular, nombre, apellido);
            personaCreada = true;
        }

        crearBoleta(persona, numeroBoleta, valorBoleta);
        return new ResultadoFilaCargue(personaCreada, true);
    }

    private Persona crearPersona(String numeroCelular, String nombre, String apellido) {
        LocalDateTime now = LocalDateTime.now();
        Persona persona = new Persona();
        persona.setNumeroCelular(numeroCelular);
        persona.setNombre(nombre);
        persona.setApellido(apellido);
        persona.setEstado(EstadoPersona.ACTIVO);
        persona.setCreatedAt(now);
        persona.setUpdatedAt(now);
        return personaRepository.saveAndFlush(persona);
    }

    private void crearBoleta(Persona persona, String numeroBoleta, BigDecimal valorBoleta) {
        LocalDateTime now = LocalDateTime.now();
        Boleta boleta = new Boleta();
        boleta.setPersona(persona);
        boleta.setNumeroBoleta(numeroBoleta);
        boleta.setValorBoleta(valorBoleta);
        boleta.setEstado(EstadoBoleta.ACTIVA);
        boleta.setCreatedAt(now);
        boleta.setUpdatedAt(now);
        boletaRepository.saveAndFlush(boleta);
    }

    private String normalizarNumeroBoleta(String numeroBoleta) {
        String valor = numeroBoleta == null ? "" : numeroBoleta.trim();
        if (!StringUtils.hasText(valor)) {
            throw new ReglaNegocioException("BOLETA_REQUERIDA", "El numero de boleta es obligatorio");
        }
        if (valor.length() > 50) {
            throw new ReglaNegocioException("BOLETA_INVALIDA", "El numero de boleta supera 50 caracteres");
        }
        return valor;
    }

    private BigDecimal normalizarValorBoleta(String valorBoleta) {
        String valor = valorBoleta == null ? "" : valorBoleta.trim();
        if (!StringUtils.hasText(valor)) {
            throw new ReglaNegocioException("VALOR_BOLETA_REQUERIDO", "El valor de la boleta es obligatorio");
        }

        String normalizado;
        if (valor.contains(",") && valor.contains(".")) {
            normalizado = valor.replace(".", "").replace(",", ".");
        } else if (valor.contains(",")) {
            normalizado = valor.replace(",", ".");
        } else {
            normalizado = valor;
        }

        try {
            BigDecimal monto = new BigDecimal(normalizado);
            if (monto.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ReglaNegocioException(
                        "VALOR_BOLETA_INVALIDO",
                        "El valor de la boleta debe ser mayor que cero"
                );
            }
            return monto;
        } catch (NumberFormatException exception) {
            throw new ReglaNegocioException(
                    "VALOR_BOLETA_INVALIDO",
                    "El valor de la boleta no es un numero valido"
            );
        }
    }

    private String normalizarTexto(String valor, String campo) {
        String limpio = valor == null ? "" : valor.trim();
        if (!StringUtils.hasText(limpio)) {
            throw new ReglaNegocioException(
                    campo.toUpperCase() + "_REQUERIDO",
                    "El campo " + campo + " es obligatorio"
            );
        }
        if (limpio.length() > 100) {
            throw new ReglaNegocioException(
                    campo.toUpperCase() + "_INVALIDO",
                    "El campo " + campo + " supera 100 caracteres"
            );
        }
        return limpio;
    }
}
