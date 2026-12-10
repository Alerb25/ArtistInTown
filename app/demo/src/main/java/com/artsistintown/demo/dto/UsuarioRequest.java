package com.artsistintown.demo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UsuarioRequest(
        @NotBlank String nombreUsuario,
        @NotBlank @Email String email,
        @NotBlank String rol) {
}