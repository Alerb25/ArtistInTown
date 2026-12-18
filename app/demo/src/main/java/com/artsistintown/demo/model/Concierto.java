package com.artsistintown.demo.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Concierto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long conciertoId;

    @Column(nullable = false, length = 50)
    private String artistaId;

    @Column(nullable = false, length = 100)
    private String nombreArtista;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, length = 50)
    private String ciudad;

    @Column(nullable = false, length = 100)
    private String recinto;

    @Column(nullable = false)
    private double precio;
}