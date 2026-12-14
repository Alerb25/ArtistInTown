package com.artsistintown.demo.dto;

public record ArtistaResponse(
        String artistaId,
        String nombreArtista,
        String generoMusica,
        String foto,
        String biografia,
        int oyentesMensuales) {
}