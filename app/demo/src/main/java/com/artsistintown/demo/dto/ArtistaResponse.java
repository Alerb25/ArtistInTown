package com.artsistintown.demo.dto;

import com.artsistintown.demo.model.Artista;

public record ArtistaResponse(
        Long artistaId,
        String nombreArtista,
        String generoMusica,
        String foto,
        int oyentesMensuales) {

    public static ArtistaResponse from(Artista a) {
        return new ArtistaResponse(a.getArtista_id(), a.getNombre_artista(),
                a.getGenero_musica(), a.getFoto(), a.getOyentes_mensuales());
    }
}