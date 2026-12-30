package com.example.aquacontrol_backend.auth.security;

import com.example.aquacontrol_backend.usuario.entity.Rol;
import com.example.aquacontrol_backend.usuario.entity.UsuarioEntity;
import com.example.aquacontrol_backend.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtSesionTest {
    @Test
    void tokenIncluyeVersionYRegistraUltimoAcceso() {
        var repo = mock(UsuarioRepository.class);
        var encoder = mock(JwtEncoder.class);
        var usuario = new UsuarioEntity("admin.ariztia", "hash", Rol.ADMIN);
        usuario.cambiarPasswordHash("hash-nuevo");
        when(repo.findByUsernameParaActualizar("admin.ariztia")).thenReturn(Optional.of(usuario));
        when(encoder.encode(any(JwtEncoderParameters.class))).thenAnswer(inv -> {
            JwtEncoderParameters params = inv.getArgument(0);
            var claims = params.getClaims().getClaims();
            assertEquals("admin.ariztia", claims.get("sub"));
            assertEquals("ROLE_ADMIN", claims.get("rol"));
            assertEquals(1L, claims.get("versionSesion"));
            return new Jwt("token-prueba", null, null,
                    java.util.Map.of("alg", "RS256"), claims);
        });
        var auth = new UsernamePasswordAuthenticationToken("admin.ariztia", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        assertEquals("token-prueba", new JwtService(encoder, repo).generarToken(auth));
        assertNotNull(usuario.getUltimoAcceso());
    }

    @Test
    void noSeEmiteTokenParaCuentaInactiva() {
        var repo = mock(UsuarioRepository.class);
        var encoder = mock(JwtEncoder.class);
        var usuario = new UsuarioEntity("operario", "hash", Rol.OPERARIO);
        usuario.desactivar();
        when(repo.findByUsernameParaActualizar("operario")).thenReturn(Optional.of(usuario));
        var auth = new UsernamePasswordAuthenticationToken("operario", null,
                List.of(new SimpleGrantedAuthority("ROLE_OPERARIO")));
        assertThrows(BadCredentialsException.class, () -> new JwtService(encoder, repo).generarToken(auth));
        verifyNoInteractions(encoder);
        assertNull(usuario.getUltimoAcceso());
    }
}
