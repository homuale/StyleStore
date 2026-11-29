package com.style_store.demo.dto;

/** Datos públicos de un usuario para la API (nunca incluye la contraseña). */
public record UsuarioResumen(Long id, String nombre, String correo, String rol) {
}
