package com.artsistintown.demo.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.artsistintown.demo.dto.ConciertoRequest;
import com.artsistintown.demo.dto.ConciertoResponse;
import com.artsistintown.demo.service.ConciertoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/conciertos")
@RequiredArgsConstructor
public class ConciertoController {

    private final ConciertoService conciertoService;

    // filtra o por ciudad o por artista
    @GetMapping
    public Page<ConciertoResponse> listar(@RequestParam(required = false) String ciudad,
            @RequestParam(required = false) String artistaId,
            Pageable pageable) {
        return conciertoService.listar(ciudad, artistaId, pageable);
    }

    // CRUD de concierto
    @GetMapping("/{id}")
    public ConciertoResponse obtener(@PathVariable Long id) {
        return conciertoService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@permisos.admin(authentication)")
    public ConciertoResponse crear(@Valid @RequestBody ConciertoRequest req) {
        return conciertoService.crear(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permisos.admin(authentication)")
    public ConciertoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ConciertoRequest req) {
        return conciertoService.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@permisos.admin(authentication)")
    public void eliminar(@PathVariable Long id) {
        conciertoService.eliminar(id);
    }
}
