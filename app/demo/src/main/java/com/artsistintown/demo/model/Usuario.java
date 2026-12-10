package com.artsistintown.demo.model;
import java.util.List;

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
public class Usuario {
    //Atributos
    public static final List<String> ROLES = List.of("Administrador", "Registrado", "Invitado");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long usuario_id;

    @Column(nullable = false)
    private String nombre_usuario;

    @Column(nullable = false, unique=true)
    private  String email;

    @Column(nullable = false)
    private String rol;

    //Relaciones
}
