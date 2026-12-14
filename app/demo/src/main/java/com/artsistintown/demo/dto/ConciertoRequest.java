package com.artsistintown.demo.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ConciertoRequest(
                @NotNull LocalDate fecha,
                @NotBlank String ciudad,
                @NotBlank String recinto,
                @PositiveOrZero double precio,
                @NotBlank String artistaId) {
}