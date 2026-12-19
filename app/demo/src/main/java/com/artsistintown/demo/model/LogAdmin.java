package com.artsistintown.demo.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Registro de una accion hecha por un administrador. No tiene claves ajenas: el
 * administrador y lo afectado se guardan como copia (id y texto) para que el registro
 * se conserve aunque despues se eliminen.
 */
@Entity
@Table(name = "log_admin")
@Getter
@Setter
@NoArgsConstructor
public class LogAdmin {

    public static final int MAX_DETALLE = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long logId;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false)
    private Long adminId;

    @Column(nullable = false, length = 50)
    private String nombreAdmin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AccionAdmin accion;

    // id del usuario, concierto o entrada afectado
    private Long entidadId;

    @Column(nullable = false, length = MAX_DETALLE)
    private String detalle;
}
