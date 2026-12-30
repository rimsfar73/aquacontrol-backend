package com.example.aquacontrol_backend.usuario.service;

import com.example.aquacontrol_backend.common.exception.ResourceNotFoundException;
import com.example.aquacontrol_backend.usuario.dto.*;
import com.example.aquacontrol_backend.usuario.entity.Rol;
import com.example.aquacontrol_backend.usuario.entity.UsuarioEntity;
import com.example.aquacontrol_backend.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GestionUsuariosServiceTest {
    private UsuarioRepository repo;
    private PasswordEncoder encoder;
    private GestionUsuariosService service;

    @BeforeEach
    void setup() {
        repo = mock(UsuarioRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new GestionUsuariosService(repo, encoder);
    }

    private UsuarioEntity cuenta(Rol rol) {
        return new UsuarioEntity("trabajador.1", "hash-inicial", rol);
    }

    @Test
    void altaCodificaPasswordYRetornaDatosPublicos() {
        when(encoder.encode("ClaveSegura123")).thenReturn("hash-bcrypt");
        when(repo.saveAndFlush(any(UsuarioEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        var creado = service.crear(new UsuarioCrearRequest("trabajador.1", "Trabajador Uno",
                "ClaveSegura123", Rol.OPERARIO));
        assertEquals("trabajador.1", creado.username());
        assertEquals("Trabajador Uno", creado.nombre());
        assertEquals("OPERARIO", creado.rol());
        assertTrue(creado.activo());
        verify(repo).saveAndFlush(argThat(u -> "hash-bcrypt".equals(u.getPasswordHash())));
    }

    @Test
    void usuarioDuplicadoDevuelve409() {
        when(repo.existsByUsername("trabajador.1")).thenReturn(true);
        var error = assertThrows(ResponseStatusException.class, () -> service.crear(
                new UsuarioCrearRequest("trabajador.1", "Trabajador Uno", "ClaveSegura123", Rol.OPERARIO)));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(encoder);
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    void noSePuedeCrearAdminDesdeCrud() {
        var ex = assertThrows(ResponseStatusException.class, () -> service.crear(
                new UsuarioCrearRequest("otro.admin", "Admin", "ClaveSegura123", Rol.ADMIN)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(repo, encoder);
    }

    @Test
    void listarIncluyeActivosEInactivos() {
        UsuarioEntity activo = cuenta(Rol.OPERARIO);
        UsuarioEntity inactivo = new UsuarioEntity("trabajador.2", "hash", Rol.SUPERVISOR);
        inactivo.desactivar();
        when(repo.findAll(Sort.by("username"))).thenReturn(List.of(activo, inactivo));
        var lista = service.listar();
        assertEquals(2, lista.size());
        assertTrue(lista.get(0).activo());
        assertFalse(lista.get(1).activo());
    }

    @Test
    void actualizarRolRevocaSesionPeroNombreSoloNo() {
        UsuarioEntity usuario = cuenta(Rol.OPERARIO);
        when(repo.findByIdParaActualizar(1L)).thenReturn(Optional.of(usuario));
        service.actualizar(1L, new UsuarioActualizarRequest("Nuevo nombre", Rol.OPERARIO, true));
        assertEquals(0L, usuario.getVersionSesion());
        var actualizado = service.actualizar(1L, new UsuarioActualizarRequest("Nuevo nombre", Rol.SUPERVISOR, true));
        assertEquals("SUPERVISOR", actualizado.rol());
        assertEquals(1L, usuario.getVersionSesion());
        assertEquals("trabajador.1", actualizado.username());
    }

    @Test
    void desactivacionEsLogicaIdempotenteYRevocaSesion() {
        UsuarioEntity usuario = cuenta(Rol.OPERARIO);
        when(repo.findByIdParaActualizar(1L)).thenReturn(Optional.of(usuario));
        service.desactivar(1L);
        service.desactivar(1L);
        assertFalse(usuario.isActivo());
        assertEquals(1L, usuario.getVersionSesion());
        verify(repo, never()).deleteById(anyLong());
        service.actualizar(1L, new UsuarioActualizarRequest("Trabajador Uno", Rol.OPERARIO, true));
        assertTrue(usuario.isActivo());
        assertEquals(2L, usuario.getVersionSesion());
    }

    @Test
    void adminNoPuedeSerEliminadoNiModificadoPorCrud() {
        when(repo.findByIdParaActualizar(1L)).thenReturn(Optional.of(cuenta(Rol.ADMIN)));
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.desactivar(1L)).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.actualizar(1L, new UsuarioActualizarRequest("Admin", Rol.OPERARIO, false))).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.resetPassword(1L, new PasswordResetRequest("ClaveSegura123"))).getStatusCode());
        verifyNoInteractions(encoder);
    }

    @Test
    void idInexistenteNoSeModifica() {
        when(repo.findByIdParaActualizar(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.desactivar(99L));
    }

    @Test
    void cambiarMiPasswordRequiereLaActualYRevocaSesion() {
        UsuarioEntity usuario = cuenta(Rol.OPERARIO);
        when(repo.findByUsernameParaActualizar("trabajador.1")).thenReturn(Optional.of(usuario));
        when(encoder.matches("actual", "hash-inicial")).thenReturn(true);
        when(encoder.encode("ClaveSegura123")).thenReturn("hash-nuevo");
        service.cambiarMiPassword("trabajador.1", new PasswordCambioRequest("actual", "ClaveSegura123"));
        assertEquals("hash-nuevo", usuario.getPasswordHash());
        assertEquals(1L, usuario.getVersionSesion());
    }

    @Test
    void claveActualErroneaNoCambiaNada() {
        UsuarioEntity usuario = cuenta(Rol.OPERARIO);
        when(repo.findByUsernameParaActualizar("trabajador.1")).thenReturn(Optional.of(usuario));
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.cambiarMiPassword("trabajador.1",
                        new PasswordCambioRequest("incorrecta", "ClaveSegura123"))).getStatusCode());
        assertEquals(0L, usuario.getVersionSesion());
        assertEquals("hash-inicial", usuario.getPasswordHash());
        verify(encoder, never()).encode(any());
    }

    @Test
    void resetPorAdminRevocaSesion() {
        UsuarioEntity usuario = cuenta(Rol.SUPERVISOR);
        when(repo.findByIdParaActualizar(1L)).thenReturn(Optional.of(usuario));
        when(encoder.encode("ClaveSegura123")).thenReturn("hash-nuevo");
        service.resetPassword(1L, new PasswordResetRequest("ClaveSegura123"));
        assertEquals("hash-nuevo", usuario.getPasswordHash());
        assertEquals(1L, usuario.getVersionSesion());
    }

    @Test
    void passwordDemasiadoLargaEnBytesEsRechazada() {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> GestionUsuariosService.validarPasswordNueva("á".repeat(37))).getStatusCode());
    }
}
