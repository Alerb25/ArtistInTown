package com.artsistintown.demo.dto;

import java.time.LocalDateTime;

import com.artsistintown.demo.model.AccionAdmin;
import com.artsistintown.demo.model.LogAdmin;

public record LogAdminResponse(
        Long logId,
        LocalDateTime fecha,
        Long adminId,
        String nombreAdmin,
        AccionAdmin accion,
        Long entidadId,
        String detalle) {

    public static LogAdminResponse from(LogAdmin l) {
        return new LogAdminResponse(l.getLogId(), l.getFecha(), l.getAdminId(), l.getNombreAdmin(),
                l.getAccion(), l.getEntidadId(), l.getDetalle());
    }
}
