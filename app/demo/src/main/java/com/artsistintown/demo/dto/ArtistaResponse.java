package com.artsistintown.demo.dto;

import com.artsistintown.demo.model.Artista;

public record ArtistaResponse(
        Long artistaId,
        String nombreArtista,
        String generoMusica,
        String foto,
        int oyentesMensuales) {

    public static ArtistaResponse from(Artista a) {
        return new ArtistaResponse(a.getArtistaId(), a.getNombreArtista(),
                a.getGeneroMusica(), a.getFoto(), a.getOyentesMensuales());
    }
}