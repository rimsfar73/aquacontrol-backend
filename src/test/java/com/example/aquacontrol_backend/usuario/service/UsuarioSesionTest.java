package com.example.aquacontrol_backend.usuario.service;

import com.example.aquacontrol_backend.usuario.entity.Rol;
import com.example.aquacontrol_backend.usuario.entity.UsuarioEntity;
import com.example.aquacontrol_backend.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioSesionTest {
    @Test
    void sesionExigeCuentaActivaRolYVersionActuales() {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        var service = new UsuarioService(repo);
        var usuario = new UsuarioEntity("operario", "hash", Rol.OPERARIO);
        when(repo.findByUsername("operario")).thenReturn(Optional.of(usuario));
        assertTrue(service.sesionValida("operario", "ROLE_OPERARIO", 0));
        assertFalse(service.sesionValida("operario", "ROLE_ADMIN", 0));

        usuario.desactivar();
        assertFalse(service.sesionValida("operario", "ROLE_OPERARIO", 0));
        assertFalse(service.sesionValida("operario", "ROLE_OPERARIO", 1));

        usuario.actualizarDatos("Operario", Rol.SUPERVISOR, true);
        assertFalse(service.sesionValida("operario", "ROLE_OPERARIO", 0));
        assertFalse(service.sesionValida("operario", "ROLE_SUPERVISOR", 1));
        assertTrue(service.sesionValida("operario", "ROLE_SUPERVISOR", 2));

        usuario.cambiarPasswordHash("hash-nuevo");
        assertFalse(service.sesionValida("operario", "ROLE_SUPERVISOR", 2));
        assertTrue(service.sesionValida("operario", "ROLE_SUPERVISOR", 3));
    }
}
