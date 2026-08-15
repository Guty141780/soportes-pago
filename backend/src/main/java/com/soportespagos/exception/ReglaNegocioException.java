package com.soportespagos.exception;

import org.springframework.http.HttpStatus;

public class ReglaNegocioException extends ApiException {

    public ReglaNegocioException(String code, String message) {
        super(code, message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
