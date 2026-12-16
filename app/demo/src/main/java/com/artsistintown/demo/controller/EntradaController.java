package com.artsistintown.demo.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.artsistintown.demo.dto.EntradaRequest;
import com.artsistintown.demo.dto.EntradaResponse;
import com.artsistintown.demo.service.EntradaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/entradas")
@RequiredArgsConstructor
public class EntradaController {

    private final EntradaService entradaService;

    // valida la entrada si el usuario y el concierto existen
    // genera el cod UUID pal qrcode
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@permisos.usuario(authentication, #req.usuarioId())")
    public EntradaResponse marcarAsistencia(@Valid @RequestBody EntradaRequest req) {
        return entradaService.marcarAsistencia(req);
    }

    //CRUD
    //tb permite consultar una entrada, ver todas las entradas de un usuario y cancelarla
    @GetMapping("/{id}")
    @PreAuthorize("@permisos.entrada(authentication, #id)")
    public EntradaResponse obtener(@PathVariable Long id) {
        return entradaService.obtener(id);
    }

    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("@permisos.usuario(authentication, #usuarioId)")
    public Page<EntradaResponse> deUsuario(@PathVariable Long usuarioId, Pageable pageable) {
        return entradaService.deUsuario(usuarioId, pageable);
    }

    // Cancelar asistencia
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@permisos.entrada(authentication, #id)")
    public void cancelar(@PathVariable Long id) {
        entradaService.cancelar(id);
    }
}
