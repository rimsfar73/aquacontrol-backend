package com.example.aquacontrol_backend.usuario.dto;

import com.example.aquacontrol_backend.usuario.entity.Rol;
import jakarta.validation.constraints.*;

// username es inmutable: identifica al usuario en JWT y la cola offline.
public record UsuarioActualizarRequest(
        @NotBlank @Size(max = 120) String nombre,
        @NotNull Rol rol,
        @NotNull Boolean activo
) {}
