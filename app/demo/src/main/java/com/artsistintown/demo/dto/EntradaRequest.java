package com.artsistintown.demo.dto;

import jakarta.validation.constraints.NotNull;

public record EntradaRequest(
        @NotNull Long usuarioId,
        @NotNull Long conciertoId) {
}