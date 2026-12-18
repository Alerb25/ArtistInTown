package com.artsistintown.demo.dto;

import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

public record ConciertosPorMes(Integer anio, Integer mes, Long total) {

    // "enero 2027"
    public String etiqueta() {
        return Month.of(mes).getDisplayName(TextStyle.FULL_STANDALONE, Locale.of("es")) + " " + anio;
    }
}
