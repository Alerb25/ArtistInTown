package com.artsistintown.demo.dto;

/**
 * Artista tal y como lo devuelve TheAudioDB. Los campos que la API no rellena llegan a null.
 *
 * @param vecesEnListas campo intCharted de TheAudioDB
 */
public record ArtistaResponse(
        String artistaId,
        String nombreArtista,
        String generoMusica,
        String foto,
        String biografia,
        String pais,
        int vecesEnListas) {
}
