package com.soportespagos.exception;

import org.springframework.http.HttpStatus;

public class CredencialesInvalidasException extends ApiException {

    public CredencialesInvalidasException() {
        super("CREDENCIALES_INVALIDAS", "Usuario o password incorrectos", HttpStatus.UNAUTHORIZED);
    }
}
