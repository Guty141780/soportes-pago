package com.soportespagos.exception;

import org.springframework.http.HttpStatus;

public class AccesoNoAutorizadoException extends ApiException {

    public AccesoNoAutorizadoException(String code, String message) {
        super(code, message, HttpStatus.FORBIDDEN);
    }
}
