package com.artsistintown.demo.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.artsistintown.demo.dto.ArtistaRequest;
import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.service.ArtistaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/artistas")
@RequiredArgsConstructor
public class ArtistaController {

    private final ArtistaService artistaService;

    //filtra por genero de musica
    @GetMapping
    public Page<ArtistaResponse> listar(@RequestParam(required = false) String genero, Pageable pageable) {
        return artistaService.listar(genero, pageable);
    }

    //top 10 artistas con mas oyentes mensuales
    @GetMapping("/top")
    public List<ArtistaResponse> top10() {
        return artistaService.top10();
    }

    //CRUD de artista
    @GetMapping("/{id}")
    public ArtistaResponse obtener(@PathVariable Long id) {
        return artistaService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ArtistaResponse crear(@Valid @RequestBody ArtistaRequest req) {
        return artistaService.crear(req);
    }

    @PutMapping("/{id}")
    public ArtistaResponse actualizar(@PathVariable Long id, @Valid @RequestBody ArtistaRequest req) {
        return artistaService.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        artistaService.eliminar(id);
    }
}
