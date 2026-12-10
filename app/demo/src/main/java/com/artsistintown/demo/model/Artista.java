package com.artsistintown.demo.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Getter
@Setter
@ToString
@NoArgsConstructor
public class Artista {
    //atributos
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long artista_id;

    @Column(nullable = false)
    private String nombre_artista;
 
    @Column(nullable = false, unique=true)
    private  String genero_musica;

    @Column(nullable = false)
    private String foto;
    
    @Column(nullable = false)
    private int oyentes_mensuales;

    //Relaciones
    //Artista 1:N Concierto
    @ToString.Exclude
    @OneToMany(cascade=CascadeType.REMOVE,mappedBy = "artista", orphanRemoval = true)
    private List<Concierto> conciertos = new ArrayList<>();

    //
}
