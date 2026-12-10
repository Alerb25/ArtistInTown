package com.artsistintown.demo.dto;

import java.time.LocalDate;

import com.artsistintown.demo.model.Entrada;

public record EntradaResponse(
        Long entradaId,
        String codigoEntrada,
        Long usuarioId,
        Long conciertoId,
        String nombreArtista,
        String ciudad,
        String recinto,
        LocalDate fecha) {

    public static EntradaResponse from(Entrada e) {
        var c = e.getConcierto();
        return new EntradaResponse(e.getEntradaId(), e.getCodigoEntrada(),
                e.getUsuario().getUsuarioId(), c.getConciertoId(),
                c.getArtista().getNombre_artista(), c.getCiudad(), c.getRecinto(), c.getFecha());
    }
}