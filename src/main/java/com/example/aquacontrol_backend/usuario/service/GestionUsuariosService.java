package com.example.aquacontrol_backend.usuario.service;

import com.example.aquacontrol_backend.common.exception.ResourceNotFoundException;
import com.example.aquacontrol_backend.usuario.dto.*;
import com.example.aquacontrol_backend.usuario.entity.Rol;
import com.example.aquacontrol_backend.usuario.entity.UsuarioEntity;
import com.example.aquacontrol_backend.usuario.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class GestionUsuariosService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public GestionUsuariosService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioGestionDTO> listar() {
        return usuarios.findAll(Sort.by("username")).stream()
                .map(UsuarioGestionDTO::desde).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioGestionDTO obtener(Long id) {
        return UsuarioGestionDTO.desde(usuarios.findById(id)
                .orElseThrow(() -> noExiste(id)));
    }

    @Transactional
    public UsuarioGestionDTO crear(UsuarioCrearRequest dto) {
        validarRolOperativo(dto.rol());
        validarPasswordNueva(dto.password());
        if (usuarios.existsByUsername(dto.username())) throw conflictoUsername();

        UsuarioEntity nuevo = new UsuarioEntity(dto.username(),
                encoder.encode(dto.password()), dto.rol());
        nuevo.actualizarDatos(dto.nombre().strip(), dto.rol(), true);
        try {
            return UsuarioGestionDTO.desde(usuarios.saveAndFlush(nuevo));
        } catch (DataIntegrityViolationException ex) {
            // La restricción UNIQUE protege también frente a altas simultáneas.
            throw conflictoUsername();
        }
    }

    @Transactional
    public UsuarioGestionDTO actualizar(Long id, UsuarioActualizarRequest dto) {
        UsuarioEntity usuario = paraActualizar(id);
        protegerAdmin(usuario);
        validarRolOperativo(dto.rol());
        usuario.actualizarDatos(dto.nombre().strip(), dto.rol(), dto.activo());
        return UsuarioGestionDTO.desde(usuario);
    }

    @Transactional
    public void desactivar(Long id) {
        UsuarioEntity usuario = paraActualizar(id);
        protegerAdmin(usuario);
        usuario.desactivar();
    }

    @Transactional
    public void resetPassword(Long id, PasswordResetRequest dto) {
        UsuarioEntity usuario = paraActualizar(id);
        protegerAdmin(usuario);
        validarPasswordNueva(dto.password());
        usuario.cambiarPasswordHash(encoder.encode(dto.password()));
    }

    @Transactional
    public void cambiarMiPassword(String username, PasswordCambioRequest dto) {
        UsuarioEntity usuario = usuarios.findByUsernameParaActualizar(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!usuario.isActivo() || !encoder.matches(dto.passwordActual(), usuario.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        validarPasswordNueva(dto.passwordNueva());
        usuario.cambiarPasswordHash(encoder.encode(dto.passwordNueva()));
    }

    private UsuarioEntity paraActualizar(Long id) {
        return usuarios.findByIdParaActualizar(id).orElseThrow(() -> noExiste(id));
    }

    private static void protegerAdmin(UsuarioEntity usuario) {
        if (usuario.getRol() == Rol.ADMIN)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Las cuentas ADMIN solo se provisionan fuera de este CRUD");
    }

    private static void validarRolOperativo(Rol rol) {
        if (rol != Rol.OPERARIO && rol != Rol.SUPERVISOR)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol no administrable");
    }

    public static void validarPasswordNueva(String password) {
        if (password == null || password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Contraseña: mínimo 12 caracteres y máximo 72 bytes UTF-8");
    }

    private static ResourceNotFoundException noExiste(Long id) {
        return new ResourceNotFoundException("Usuario no encontrado: " + id);
    }

    private static ResponseStatusException conflictoUsername() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Usuario ya existe");
    }
}
