package com.artsistintown.demo.email;

import java.time.LocalDate;

/**
 * Se publica al crear una entrada. Lleva copiados los datos que necesita el email
 * para no depender de entidades JPA fuera de la transaccion.
 */
public record EntradaCreadaEvent(
        String email,
        String nombreUsuario,
        String nombreArtista,
        LocalDate fecha,
        String ciudad,
        String recinto,
        String codigoEntrada) {
}
