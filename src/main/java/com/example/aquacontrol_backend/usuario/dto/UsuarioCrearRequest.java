package com.example.aquacontrol_backend.usuario.dto;

import com.example.aquacontrol_backend.usuario.entity.Rol;
import jakarta.validation.constraints.*;

public record UsuarioCrearRequest(
        @NotBlank @Pattern(regexp = "[a-z0-9._-]{3,80}") String username,
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Size(min = 12, max = 72) String password,
        @NotNull Rol rol
) {}
