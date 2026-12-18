package com.artsistintown.demo.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.artsistintown.demo.dto.UsuarioResponse;
import com.artsistintown.demo.service.UsuarioService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UsuarioService usuarioService;

    // usuario que ha iniciado sesion (correo y contraseña, Google o GitHub)
    @GetMapping("/me")
    public UsuarioResponse me(Authentication auth) {
        return usuarioService.obtener(Long.valueOf(auth.getName()));
    }
}
