package com.artsistintown.demo.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

// los tamanos coinciden con las columnas de BDD/bdd.sql (precio es DECIMAL(8,2))
public record ConciertoRequest(
                @NotNull LocalDate fecha,
                @NotBlank @Size(max = 50) String ciudad,
                @NotBlank @Size(max = 100) String recinto,
                @PositiveOrZero @DecimalMax("999999.99") double precio,
                @NotBlank @Size(max = 50) String artistaId) {
}
