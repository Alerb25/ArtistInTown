package com.artsistintown.demo.model;

import java.sql.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Getter
@Setter
@ToString
@NoArgsConstructor
public class Concierto {
    //Atributos
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long concierto_id;

    @Column(nullable = false)
    private Date fecha;

    @Column(nullable = false, unique=true)
    private  String ciudad;

    @Column(nullable = false)
    private String recinto;
    
    @Column(nullable = false)
    private double precio;

    //Relaciones
}
