package com.artsistintown.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

public record ArtistaRequest(
        @NotBlank String nombreArtista,
        @NotBlank String generoMusica,
        @NotBlank String foto,
        @PositiveOrZero int oyentesMensuales) {
}