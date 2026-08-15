package com.soportespagos.util;

import com.soportespagos.exception.ReglaNegocioException;
import org.springframework.util.StringUtils;

/**
 * Normalización y validación de celulares de Colombia (10 dígitos iniciando en 3).
 */
public final class NumeroCelularColombia {

    private static final String PATRON = "^3\\d{9}$";

    private NumeroCelularColombia() {
    }

    public static String normalizar(String valor) {
        if (!StringUtils.hasText(valor)) {
            throw new ReglaNegocioException("CELULAR_REQUERIDO", "El numero de celular es obligatorio");
        }

        String digitos = valor.replaceAll("\\D", "");
        if (digitos.startsWith("57") && digitos.length() == 12) {
            digitos = digitos.substring(2);
        }

        if (!digitos.matches(PATRON)) {
            throw new ReglaNegocioException(
                    "CELULAR_INVALIDO",
                    "El numero de celular debe tener 10 digitos y empezar por 3 (Colombia)"
            );
        }
        return digitos;
    }

    public static boolean esValido(String valor) {
        if (!StringUtils.hasText(valor)) {
            return false;
        }
        try {
            normalizar(valor);
            return true;
        } catch (ReglaNegocioException exception) {
            return false;
        }
    }
}
