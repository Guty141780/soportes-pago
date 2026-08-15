package com.soportespagos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.soportespagos.dto.LoginRequest;
import com.soportespagos.dto.LoginResponse;
import com.soportespagos.entity.Administrador;
import com.soportespagos.entity.EstadoAdministrador;
import com.soportespagos.exception.CredencialesInvalidasException;
import com.soportespagos.repository.AdministradorRepository;
import com.soportespagos.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AdministradorRepository administradorRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(administradorRepository, passwordEncoder, jwtService);
    }

    @Test
    void loginCorrectoRetornaTokenBearer() {
        Administrador administrador = administradorActivo("$2a$hash");
        LoginRequest request = new LoginRequest("admin", "password");

        when(administradorRepository.findByUsuario("admin")).thenReturn(Optional.of(administrador));
        when(passwordEncoder.matches("password", "$2a$hash")).thenReturn(true);
        when(jwtService.generateAdminToken(administrador)).thenReturn("jwt-token");

        LoginResponse response = authService.login(request);

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
    }

    @Test
    void usuarioInexistenteRespondeCredencialesInvalidas() {
        LoginRequest request = new LoginRequest("admin", "password");
        when(administradorRepository.findByUsuario("admin")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(CredencialesInvalidasException.class);

        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void passwordIncorrectoRespondeCredencialesInvalidas() {
        Administrador administrador = administradorActivo("$2a$hash");
        LoginRequest request = new LoginRequest("admin", "password");

        when(administradorRepository.findByUsuario("admin")).thenReturn(Optional.of(administrador));
        when(passwordEncoder.matches("password", "$2a$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(CredencialesInvalidasException.class);

        verify(passwordEncoder).matches("password", "$2a$hash");
        verifyNoInteractions(jwtService);
    }

    @Test
    void administradorInactivoRespondeCredencialesInvalidas() {
        Administrador administrador = administradorInactivo();
        LoginRequest request = new LoginRequest("admin", "password");

        when(administradorRepository.findByUsuario("admin")).thenReturn(Optional.of(administrador));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(CredencialesInvalidasException.class);

        verifyNoInteractions(passwordEncoder, jwtService);
    }

    private Administrador administradorActivo(String passwordHash) {
        Administrador administrador = mock(Administrador.class);
        when(administrador.getPasswordHash()).thenReturn(passwordHash);
        when(administrador.getEstado()).thenReturn(EstadoAdministrador.ACTIVO);
        return administrador;
    }

    private Administrador administradorInactivo() {
        Administrador administrador = mock(Administrador.class);
        when(administrador.getEstado()).thenReturn(EstadoAdministrador.INACTIVO);
        return administrador;
    }
}
