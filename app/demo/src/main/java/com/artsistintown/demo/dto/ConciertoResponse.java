package com.artsistintown.demo.dto;

import java.time.LocalDate;

import com.artsistintown.demo.model.Concierto;

public record ConciertoResponse(
        Long conciertoId,
        LocalDate fecha,
        String ciudad,
        String recinto,
        double precio,
        String artistaId,
        String nombreArtista,
        // pagina del evento en SeatGeek; null en los conciertos creados por un administrador
        String url) {

    public static ConciertoResponse from(Concierto c) {
        return new ConciertoResponse(c.getConciertoId(), c.getFecha(), c.getCiudad(),
                c.getRecinto(), c.getPrecio(), c.getArtistaId(), c.getNombreArtista(), c.getUrl());
    }
}