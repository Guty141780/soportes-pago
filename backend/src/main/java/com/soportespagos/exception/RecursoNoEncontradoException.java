package com.soportespagos.exception;

import org.springframework.http.HttpStatus;

public class RecursoNoEncontradoException extends ApiException {

    public RecursoNoEncontradoException(String code, String message) {
        super(code, message, HttpStatus.NOT_FOUND);
    }
}
