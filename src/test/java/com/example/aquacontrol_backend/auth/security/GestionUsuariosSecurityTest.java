package com.example.aquacontrol_backend.auth.security;

import com.example.aquacontrol_backend.usuario.controller.GestionUsuariosController;
import com.example.aquacontrol_backend.usuario.controller.UsuarioController;
import com.example.aquacontrol_backend.usuario.dto.UsuarioGestionDTO;
import com.example.aquacontrol_backend.usuario.service.GestionUsuariosService;
import com.example.aquacontrol_backend.usuario.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {GestionUsuariosController.class, UsuarioController.class})
@Import(SecurityConfig.class)
class GestionUsuariosSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean UsuarioService usuarioService;
    @MockitoBean GestionUsuariosService gestion;
    @MockitoBean JwtDecoder jwtDecoder;

    private org.springframework.security.test.web.servlet.request
            .SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor rol(String user, String role) {
        return jwt().jwt(b -> b.subject(user).claim("rol", role))
                .authorities(new SimpleGrantedAuthority(role));
    }

    @Test
    void sinTokenNoPuedeListar() throws Exception {
        mvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
        verifyNoInteractions(gestion);
    }

    @Test
    void operarioYSupervisorNoPuedenAdministrar() throws Exception {
        for (String r : List.of("ROLE_OPERARIO", "ROLE_SUPERVISOR")) {
            mvc.perform(get("/api/v1/usuarios").with(rol("empleado", r)))
                    .andExpect(status().isForbidden());
            mvc.perform(delete("/api/v1/usuarios/8").with(rol("empleado", r)))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(gestion);
    }

    @Test
    void adminPuedeListarSinExponerHash() throws Exception {
        when(gestion.listar()).thenReturn(List.of(new UsuarioGestionDTO(
                1L, "operario", "Operario Uno", "OPERARIO", true, null, null)));
        mvc.perform(get("/api/v1/usuarios").with(rol("admin.ariztia", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("operario"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void adminPuedeCrearYDesactivar() throws Exception {
        when(gestion.crear(any())).thenReturn(new UsuarioGestionDTO(
                10L, "nuevo", "Nuevo Usuario", "OPERARIO", true, null, null));
        mvc.perform(post("/api/v1/usuarios").with(rol("admin.ariztia", "ROLE_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"nuevo","nombre":"Nuevo Usuario",
                                 "password":"ClaveSegura123","rol":"OPERARIO"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/usuarios/10"));
        mvc.perform(delete("/api/v1/usuarios/10").with(rol("admin.ariztia", "ROLE_ADMIN")))
                .andExpect(status().isNoContent());
        verify(gestion).desactivar(10L);
    }

    @Test
    void operarioPuedeCambiarSoloSuClave() throws Exception {
        mvc.perform(put("/api/v1/usuarios/me/password").with(rol("operario", "ROLE_OPERARIO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"passwordActual":"actual","passwordNueva":"ClaveSegura123"}
                                """))
                .andExpect(status().isNoContent());
        verify(gestion).cambiarMiPassword(eq("operario"), any());
        mvc.perform(put("/api/v1/usuarios/2/password").with(rol("operario", "ROLE_OPERARIO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"password":"ClaveSegura123"}
                                """))
                .andExpect(status().isForbidden());
        verify(gestion, never()).resetPassword(any(), any());
    }

    @Test
    void bearerRealPasaPorValidacionDeSesion() throws Exception {
        Jwt token = Jwt.withTokenValue("token-prueba").header("alg", "RS256")
                .subject("admin.ariztia").claim("rol", "ROLE_ADMIN")
                .claim("versionSesion", 2L).build();
        when(jwtDecoder.decode("token-prueba")).thenReturn(token);
        when(usuarioService.sesionValida("admin.ariztia", "ROLE_ADMIN", 2L))
                .thenReturn(true, false);
        when(gestion.listar()).thenReturn(List.of());

        mvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer token-prueba"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer token-prueba"))
                .andExpect(status().isUnauthorized());
        verify(gestion, times(1)).listar();
    }

    @Test
    void tokenV51SinVersionDeSesionDebeReautenticar() throws Exception {
        Jwt token = Jwt.withTokenValue("token-v51").header("alg", "RS256")
                .subject("admin.ariztia").claim("rol", "ROLE_ADMIN").build();
        when(jwtDecoder.decode("token-v51")).thenReturn(token);
        mvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer token-v51"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(gestion);
    }
}
