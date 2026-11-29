package com.style_store.demo.controller;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Expone a las vistas si hay sesión y si el usuario es ADMINISTRADOR (para mostrar u ocultar opciones). */
@ControllerAdvice
public class SesionAdvice {

    @ModelAttribute("logueado")
    public boolean logueado() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken);
    }

    @ModelAttribute("esAdmin")
    public boolean esAdmin() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream()
                .anyMatch(g -> g.getAuthority().equals("ROLE_ADMINISTRADOR"));
    }

    @ModelAttribute("usuarioActual")
    public String usuarioActual() {
        return logueado() ? SecurityContextHolder.getContext().getAuthentication().getName() : null;
    }
}
