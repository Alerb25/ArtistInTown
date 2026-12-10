package com.artsistintown.demo.dto;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.ToString;

public record ArtistaRequest(
    @NotBlank @Size(max = 50) String nombreArtista,
    @NotBlank @Size(max = 100) String generoMusica,
    @Size(max = 200) String foto,
    @PositiveOrZero Integer oyentesMensuales
) {}
