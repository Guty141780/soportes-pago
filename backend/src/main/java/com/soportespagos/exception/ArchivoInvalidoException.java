package com.soportespagos.exception;

import org.springframework.http.HttpStatus;

public class ArchivoInvalidoException extends ApiException {

    public ArchivoInvalidoException(String code, String message) {
        super(code, message, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    public ArchivoInvalidoException(String code, String message, HttpStatus status) {
        super(code, message, status);
    }
}
