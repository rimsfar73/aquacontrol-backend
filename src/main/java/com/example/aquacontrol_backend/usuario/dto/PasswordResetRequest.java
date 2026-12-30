package com.example.aquacontrol_backend.usuario.dto;

import jakarta.validation.constraints.*;

public record PasswordResetRequest(
        @NotBlank @Size(min = 12, max = 72) String password
) {}
