package com.example.aquacontrol_backend.usuario.dto;

import jakarta.validation.constraints.*;

public record PasswordCambioRequest(
        @NotBlank @Size(max = 72) String passwordActual,
        @NotBlank @Size(min = 12, max = 72) String passwordNueva
) {}
