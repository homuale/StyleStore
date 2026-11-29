package com.style_store.demo.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.style_store.demo.dto.UsuarioResumen;
import com.style_store.demo.service.TiendaService;

/** GET /api/usuarios: recurso protegido, solo para el rol ADMINISTRADOR (ver SecurityConfig). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioApiController {

    private final TiendaService tienda;

    public UsuarioApiController(TiendaService tienda) {
        this.tienda = tienda;
    }

    @GetMapping
    public List<UsuarioResumen> listar() {
        return tienda.listarUsuariosOrdenados().stream()
                .map(u -> new UsuarioResumen(u.getId(), u.getNombre(), u.getCorreo(), u.getRol().name()))
                .toList();
    }
}
