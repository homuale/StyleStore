package com.style_store.demo.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo JSON de POST /auth/login */
public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio") String correo,
        @NotBlank(message = "La contraseña es obligatoria") String contrasena) {
}
