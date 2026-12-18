package com.artsistintown.demo.dto;

// artista con conciertos guardados en la BD (los artistas en si vienen de TheAudioDB)
public record ArtistaConConciertos(String artistaId, String nombreArtista, Long conciertos) {
}
