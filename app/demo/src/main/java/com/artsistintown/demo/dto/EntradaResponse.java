package com.artsistintown.demo.dto;

import java.time.LocalDate;

import com.artsistintown.demo.model.Entrada;

public record EntradaResponse(
        Long entradaId,
        String codigoEntrada,
        Long usuarioId,
        String nombreUsuario,
        Long conciertoId,
        String nombreArtista,
        String ciudad,
        String recinto,
        LocalDate fecha) {

    public static EntradaResponse from(Entrada e) {
        var c = e.getConcierto();
        var u = e.getUsuario();
        return new EntradaResponse(e.getEntradaId(), e.getCodigoEntrada(),
                u.getUsuarioId(), u.getNombreUsuario(), c.getConciertoId(),
                c.getNombreArtista(), c.getCiudad(), c.getRecinto(), c.getFecha());
    }
}
