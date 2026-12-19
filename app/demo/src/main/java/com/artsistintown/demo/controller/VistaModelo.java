package com.artsistintown.demo.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.artsistintown.demo.dto.UsuarioResponse;
import com.artsistintown.demo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/**
 * Datos comunes a todas las paginas del frontend: el usuario con sesion iniciada
 * (o null), que usa la barra de navegacion de fragments.html.
 */
@ControllerAdvice(assignableTypes = { VistaController.class, AdminVistaController.class })
@RequiredArgsConstructor
public class VistaModelo {

    private final UsuarioRepository usuarioRepository;

    @ModelAttribute("usuarioActual")
    public UsuarioResponse usuarioActual(Authentication auth) {
        Long id = usuarioId(auth);
        return id == null ? null : usuarioRepository.findById(id).map(UsuarioResponse::from).orElse(null);
    }

    // getName() es el usuarioId local (ver LoginSocialService); null si no hay sesion
    static Long usuarioId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        try {
            return Long.valueOf(auth.getName());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
