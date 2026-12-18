package com.artsistintown.demo.dto;

// artista mas seguido, con nombre y genero resueltos (si la API externa responde)
public record ArtistaPopular(String artistaId, String nombreArtista, String generoMusica, long seguidores) {
}
