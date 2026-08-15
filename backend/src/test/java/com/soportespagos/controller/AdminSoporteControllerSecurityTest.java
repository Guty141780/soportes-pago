package com.soportespagos.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.soportespagos.config.CorsProperties;
import com.soportespagos.config.SecurityConfig;
import com.soportespagos.security.JwtAuthenticationFilter;
import com.soportespagos.security.JwtProperties;
import com.soportespagos.security.JwtService;
import com.soportespagos.security.RestAccessDeniedHandler;
import com.soportespagos.security.RestAuthenticationEntryPoint;
import com.soportespagos.service.AdminSoporteService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminSoporteController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-with-at-least-32-bytes",
        "app.jwt.expiration=3600000",
        "app.cors.allowed-origins=http://localhost:4200",
        "app.cors.allowed-methods=GET,POST,PUT,PATCH,DELETE,OPTIONS",
        "app.cors.allowed-headers=Authorization,Content-Type"
})
class AdminSoporteControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AdminSoporteService adminSoporteService;

    @Test
    void endpointAdminSinTokenRequiereAutenticacion() throws Exception {
        mockMvc.perform(get("/api/admin/soportes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("NO_AUTENTICADO"));
    }

    @Test
    void endpointAdminSinRoleAdminEsRechazado() throws Exception {
        String token = jwtService.generateToken("admin", List.of("ROLE_USER"));

        mockMvc.perform(get("/api/admin/soportes")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCESO_DENEGADO"));
    }

    @Test
    void endpointAdminConRoleAdminPermiteAcceso() throws Exception {
        String token = jwtService.generateToken("admin", List.of("ROLE_ADMIN"));
        when(adminSoporteService.listar(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/soportes")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
