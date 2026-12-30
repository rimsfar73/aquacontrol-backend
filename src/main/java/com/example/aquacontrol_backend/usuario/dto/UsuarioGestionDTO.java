package com.example.aquacontrol_backend.usuario.dto;

import com.example.aquacontrol_backend.usuario.entity.UsuarioEntity;
import java.time.Instant;

// No contiene hash, contraseña ni metadatos de revocación.
public record UsuarioGestionDTO(
        Long id, String username, String nombre, String rol, boolean activo,
        Instant fechaCreacion, Instant ultimoAcceso
) {
    public static UsuarioGestionDTO desde(UsuarioEntity u) {
        return new UsuarioGestionDTO(u.getId(), u.getUsername(), u.getNombre(),
                u.getRol().name(), u.isActivo(), u.getFechaCreacion(), u.getUltimoAcceso());
    }
}
