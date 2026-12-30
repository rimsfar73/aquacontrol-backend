package com.example.aquacontrol_backend.usuario.controller;

import com.example.aquacontrol_backend.usuario.dto.*;
import com.example.aquacontrol_backend.usuario.service.GestionUsuariosService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/usuarios")
public class GestionUsuariosController {
    private final GestionUsuariosService service;

    public GestionUsuariosController(GestionUsuariosService service) {
        this.service = service;
    }

    @GetMapping
    public List<UsuarioGestionDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public UsuarioGestionDTO obtener(@PathVariable @Positive Long id) {
        return service.obtener(id);
    }

    @PostMapping
    public ResponseEntity<UsuarioGestionDTO> crear(@Valid @RequestBody UsuarioCrearRequest dto) {
        UsuarioGestionDTO creado = service.crear(dto);
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    public UsuarioGestionDTO actualizar(@PathVariable @Positive Long id,
                                        @Valid @RequestBody UsuarioActualizarRequest dto) {
        return service.actualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable @Positive Long id) {
        service.desactivar(id);
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable @Positive Long id,
                              @Valid @RequestBody PasswordResetRequest dto) {
        service.resetPassword(id, dto);
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarMiPassword(Authentication auth, @Valid @RequestBody PasswordCambioRequest dto) {
        service.cambiarMiPassword(auth.getName(), dto);
    }
}
