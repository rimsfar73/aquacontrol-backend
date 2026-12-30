package com.example.aquacontrol_backend.auth.security;

import com.example.aquacontrol_backend.usuario.repository.UsuarioRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.GrantedAuthority;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final UsuarioRepository usuarios;

    public JwtService(JwtEncoder jwtEncoder, UsuarioRepository usuarios) {
        this.jwtEncoder = jwtEncoder;
        this.usuarios = usuarios;
    }

    @Transactional
    public String generarToken(Authentication authentication) {

        Instant ahora = Instant.now();

        String rol = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Usuario sin rol valido"
                        )
                );

        var usuario = usuarios.findByUsernameParaActualizar(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));
        if (!usuario.isActivo() || !rol.equals("ROLE_" + usuario.getRol().name()))
            throw new BadCredentialsException("Credenciales inválidas");

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("aquacontrol-backend")
                .subject(authentication.getName())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(1, ChronoUnit.HOURS))
                .claim("rol", rol)
                .claim("versionSesion", usuario.getVersionSesion())
                .build();

        JwsHeader header = JwsHeader
                .with(SignatureAlgorithm.RS256)
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
        usuario.registrarAcceso(ahora);
        return token;
    }
}