package com.soportespagos.util;

import java.math.BigDecimal;

public final class UnicidadBoleta {

    public static final String CONSTRAINT = "uk_boletas_numero_valor";
    public static final String CONSTRAINT_NUMERO = "uk_boletas_numero_boleta";

    private UnicidadBoleta() {
    }

    public static String clave(String numeroBoleta, BigDecimal valorBoleta) {
        return numeroBoleta + "|" + valorBoleta.stripTrailingZeros().toPlainString();
    }

    public static String mensajeDuplicada(String numeroBoleta, BigDecimal valorBoleta) {
        return "Ya existe una boleta con el numero "
                + numeroBoleta
                + " y el valor "
                + valorBoleta.stripTrailingZeros().toPlainString();
    }

    public static String mensajeDuplicadaEnArchivo(String numeroBoleta, BigDecimal valorBoleta) {
        return "Numero de boleta duplicado dentro del archivo para el valor "
                + valorBoleta.stripTrailingZeros().toPlainString()
                + ": "
                + numeroBoleta;
    }

    public static String mensajeDuplicadaDesdeClave(String claveUnicidad) {
        int separador = claveUnicidad.indexOf('|');
        return mensajeDuplicada(
                claveUnicidad.substring(0, separador),
                new BigDecimal(claveUnicidad.substring(separador + 1))
        );
    }

    public static String mensajeDuplicadaEnArchivoDesdeClave(String claveUnicidad) {
        int separador = claveUnicidad.indexOf('|');
        return mensajeDuplicadaEnArchivo(
                claveUnicidad.substring(0, separador),
                new BigDecimal(claveUnicidad.substring(separador + 1))
        );
    }

    public static String mensajeDuplicadaSoloNumero(String numeroBoleta) {
        return "El numero de boleta ya existe: "
                + numeroBoleta
                + ". Un mismo numero con otro valor no se puede guardar mientras la base de datos conserve la restriccion unica por numero";
    }

    public static boolean esViolacion(Throwable throwable) {
        return contieneConstraint(throwable, CONSTRAINT) || contieneConstraint(throwable, CONSTRAINT_NUMERO);
    }

    public static boolean esViolacionSoloNumero(Throwable throwable) {
        return contieneConstraint(throwable, CONSTRAINT_NUMERO);
    }

    private static boolean contieneConstraint(Throwable throwable, String nombreConstraint) {
        Throwable actual = throwable;
        while (actual != null) {
            String mensaje = actual.getMessage();
            if (mensaje != null && mensaje.toLowerCase().contains(nombreConstraint)) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }
}
