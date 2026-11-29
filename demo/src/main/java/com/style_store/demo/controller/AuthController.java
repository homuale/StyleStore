package com.style_store.demo.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.style_store.demo.dto.LoginRequest;
import com.style_store.demo.security.JwtService;
import com.style_store.demo.security.UsuarioDetailsService;

import jakarta.validation.Valid;

/** POST /auth/login con {"correo": "...", "contrasena": "..."} -> devuelve {"token": "..."} */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UsuarioDetailsService usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthController(UsuarioDetailsService usuarios, PasswordEncoder encoder, JwtService jwtService) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        UserDetails usuario;
        try {
            usuario = usuarios.loadUserByUsername(req.correo());
        } catch (UsernameNotFoundException e) {
            return credencialesInvalidas();
        }
        if (!encoder.matches(req.contrasena(), usuario.getPassword())) {
            return credencialesInvalidas();
        }
        String rol = usuario.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("token", jwtService.generateToken(usuario.getUsername(), rol));
        cuerpo.put("tipo", "Bearer");
        cuerpo.put("rol", rol);
        cuerpo.put("expiraEnMs", jwtService.getExpiration());
        return ResponseEntity.ok(cuerpo);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> invalido(MethodArgumentNotValidException e) {
        Map<String, Object> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> errores.put(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errores);
    }

    private ResponseEntity<Map<String, Object>> credencialesInvalidas() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Correo o contraseña incorrectos"));
    }
}
