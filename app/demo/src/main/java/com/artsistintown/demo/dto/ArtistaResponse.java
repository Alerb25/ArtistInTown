package com.artsistintown.demo.dto;

public record ArtistaResponse(
    Integer artistaId,
    String nombreArtista,
    String generoMusica,
    String foto,
    Integer oyentesMensuales
) {}
