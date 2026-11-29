package com.style_store.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.style_store.demo.security.JwtService;

/** Pruebas unitarias del JwtService (no necesitan base de datos). */
class JwtServiceTests {

    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres-ok";

    @Test
    void tokenGeneradoSeValidaYConservaSusDatos() {
        JwtService jwt = new JwtService(SECRETO, 3_600_000);
        String token = jwt.generateToken("admin@stylestore.com", "ADMINISTRADOR");
        assertTrue(jwt.esTokenValido(token));
        assertEquals("admin@stylestore.com", jwt.obtenerUsername(token));
        assertEquals("ADMINISTRADOR", jwt.obtenerRol(token));
    }

    @Test
    void tokenExpiradoSeRechaza() {
        JwtService jwt = new JwtService(SECRETO, -10_000);
        assertFalse(jwt.esTokenValido(jwt.generateToken("a@b.com", "VENDEDOR")));
    }

    @Test
    void tokenManipuladoSeRechaza() {
        JwtService jwt = new JwtService(SECRETO, 3_600_000);
        String token = jwt.generateToken("a@b.com", "VENDEDOR");
        assertFalse(jwt.esTokenValido(token + "x"));
        assertFalse(new JwtService("otro-secreto-distinto-de-mas-de-32-caracteres", 3_600_000).esTokenValido(token));
        assertFalse(jwt.esTokenValido("no-es-un-token"));
    }
}
