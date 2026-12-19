package com.artsistintown.demo.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.dto.LogAdminResponse;
import com.artsistintown.demo.model.AccionAdmin;
import com.artsistintown.demo.model.LogAdmin;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.LogAdminRepository;
import com.artsistintown.demo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/**
 * Registro de las acciones de administracion (tabla log_admin). Solo se guarda lo que
 * hace un usuario con rol Administrador: las mismas operaciones hechas por un usuario
 * normal sobre su propia cuenta no se registran.
 *
 * Los servicios llaman a registrar() despues de completar la operacion y dentro de su
 * transaccion: si la operacion falla o se deshace, el registro tambien.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LogAdminService {

    private final LogAdminRepository logRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public Page<LogAdminResponse> filtrar(AccionAdmin accion, String texto, Pageable pageable) {
        String t = texto == null || texto.isBlank() ? null : texto.trim();
        return logRepository.filtrar(accion, t, pageable).map(LogAdminResponse::from);
    }

    // todos los logs que cumplen los filtros, del mas reciente al mas antiguo (para exportar)
    @Transactional(readOnly = true)
    public List<LogAdminResponse> todos(AccionAdmin accion, String texto) {
        return filtrar(accion, texto, Pageable.unpaged(Sort.by(Sort.Order.desc("logId")))).getContent();
    }

    // id del administrador que hace la peticion actual; vacio si no es administrador
    public Optional<Long> adminActual() {
        return adminId(SecurityContextHolder.getContext().getAuthentication());
    }

    // registra la accion si quien hace la peticion actual es administrador
    public void registrar(AccionAdmin accion, Long entidadId, String detalle) {
        adminActual().ifPresent(admin -> guardar(admin, accion, entidadId, detalle));
    }

    private void guardar(Long adminId, AccionAdmin accion, Long entidadId, String detalle) {
        LogAdmin log = new LogAdmin();
        log.setFecha(LocalDateTime.now());
        log.setAdminId(adminId);
        log.setNombreAdmin(recortar(usuarioRepository.findById(adminId).map(Usuario::getNombreUsuario)
                .orElse("Administrador #" + adminId), 50));
        log.setAccion(accion);
        log.setEntidadId(entidadId);
        log.setDetalle(recortar(detalle, LogAdmin.MAX_DETALLE));
        logRepository.save(log);
    }

    // getName() es el usuarioId local (ver LoginSocialService y UsuarioLocal)
    private static Optional<Long> adminId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(a -> "ROLE_Administrador".equals(a.getAuthority()))) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.valueOf(auth.getName()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static String recortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max);
    }
}
