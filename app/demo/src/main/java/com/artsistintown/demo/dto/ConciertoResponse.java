package com.artsistintown.demo.dto;

import java.time.LocalDate;

import com.artsistintown.demo.model.Concierto;

public record ConciertoResponse(
        Long conciertoId,
        LocalDate fecha,
        String ciudad,
        String recinto,
        double precio,
        Long artistaId,
        String nombreArtista) {

    public static ConciertoResponse from(Concierto c) {
        return new ConciertoResponse(c.getConciertoId(), c.getFecha(), c.getCiudad(),
                c.getRecinto(), c.getPrecio(),
                c.getArtista().getArtista_id(), c.getArtista().getNombre_artista());
    }
}