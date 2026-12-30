package com.example.aquacontrol_backend.auth.service;

import com.example.aquacontrol_backend.auth.dto.LoginRequest;
import com.example.aquacontrol_backend.auth.dto.LoginResponse;
import com.example.aquacontrol_backend.auth.security.JwtService;
import com.example.aquacontrol_backend.usuario.repository.UsuarioRepository;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarios;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UsuarioRepository usuarios
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.usuarios = usuarios;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        // Serializa la verificación de contraseña con cambios de rol, estado y clave.
        // El AuthenticationManager conserva el manejo de usuario inexistente.
        usuarios.findByUsernameParaActualizar(request.username());

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.username(),
                                request.password()
                        )
                );

        String token = jwtService.generarToken(authentication);

        String rol = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .findFirst()
                .orElseThrow();

        return new LoginResponse(
                token,
                "Bearer",
                3600,
                rol
        );
    }
}