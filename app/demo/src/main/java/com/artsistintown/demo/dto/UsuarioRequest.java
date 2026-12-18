package com.artsistintown.demo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// los tamanos coinciden con las columnas de BDD/bdd.sql
public record UsuarioRequest(
        @NotBlank @Size(max = 50) String nombreUsuario,
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(max = 20) String rol) {
}
