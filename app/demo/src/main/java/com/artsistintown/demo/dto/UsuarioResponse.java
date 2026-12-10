package com.artsistintown.demo.dto;

import com.artsistintown.demo.model.Usuario;

public record UsuarioResponse(
        Long usuarioId,
        String nombreUsuario,
        String email,
        String rol) {

    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(u.getUsuarioId(), u.getNombreUsuario(), u.getEmail(), u.getRol());
    }
}