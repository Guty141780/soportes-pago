package com.soportespagos.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.soportespagos.entity.Administrador;
import io.jsonwebtoken.Claims;
import java.util.List;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String JWT_SECRET = "test-secret-with-at-least-32-bytes";

    @Test
    void generaJwtConDatosDelAdministrador() {
        JwtService jwtService = new JwtService(new JwtProperties(JWT_SECRET, 3_600_000));
        Administrador administrador = mock(Administrador.class);

        when(administrador.getId()).thenReturn(10L);
        when(administrador.getUsuario()).thenReturn("admin");

        String token = jwtService.generateAdminToken(administrador);
        Claims claims = jwtService.getClaims(token);

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(claims.getSubject()).isEqualTo("admin");
        assertThat(claims.get("usuario", String.class)).isEqualTo("admin");
        assertThat(claims.get("adminId", Integer.class)).isEqualTo(10);
        Object roles = claims.get("roles");
        assertThat(roles).isInstanceOf(List.class);
        assertThat(((List<?>) roles).get(0)).isEqualTo("ROLE_ADMIN");
    }
}
