package com.soportespagos.service;

import com.soportespagos.dto.LoginRequest;
import com.soportespagos.dto.LoginResponse;
import com.soportespagos.entity.Administrador;
import com.soportespagos.entity.EstadoAdministrador;
import com.soportespagos.exception.CredencialesInvalidasException;
import com.soportespagos.repository.AdministradorRepository;
import com.soportespagos.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final AdministradorRepository administradorRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            AdministradorRepository administradorRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.administradorRepository = administradorRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Administrador administrador = administradorRepository.findByUsuario(request.usuario())
                .filter(this::isAdministradorActivo)
                .filter(admin -> passwordEncoder.matches(request.password(), admin.getPasswordHash()))
                .orElseThrow(CredencialesInvalidasException::new);

        return new LoginResponse(jwtService.generateAdminToken(administrador), TOKEN_TYPE);
    }

    private boolean isAdministradorActivo(Administrador administrador) {
        return administrador.getEstado() == EstadoAdministrador.ACTIVO;
    }
}
