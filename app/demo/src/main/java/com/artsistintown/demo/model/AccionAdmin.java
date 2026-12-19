package com.artsistintown.demo.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Acciones de administracion que quedan registradas en log_admin.
 * Se guardan por nombre (VARCHAR), asi que no hay que renombrar las existentes.
 */
@Getter
@RequiredArgsConstructor
public enum AccionAdmin {

    USUARIO_CREADO("Usuario creado"),
    USUARIO_EDITADO("Usuario editado"),
    USUARIO_ELIMINADO("Usuario eliminado"),
    CONCIERTO_CREADO("Concierto creado"),
    CONCIERTO_EDITADO("Concierto editado"),
    CONCIERTO_ELIMINADO("Concierto eliminado"),
    ENTRADA_CREADA("Entrada creada"),
    ENTRADA_CANCELADA("Entrada cancelada");

    private final String etiqueta;
}
