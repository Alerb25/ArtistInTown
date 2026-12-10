package com.artsistintown.demo.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaRequest;
import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.model.Artista;
import com.artsistintown.demo.repository.ArtistaRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/artistas")
@RequiredArgsConstructor
@Transactional
public class ArtistaController {

    private final ArtistaRepository artistaRepository;

    //filtra por genero de musica
    @GetMapping
    public Page<ArtistaResponse> listar(@RequestParam(required = false) String genero, Pageable pageable) {
        Page<Artista> page = (genero == null || genero.isBlank())
                ? artistaRepository.findAll(pageable)
                : artistaRepository.findByGeneroMusicaIgnoreCase(genero, pageable);
        return page.map(ArtistaResponse::from);
    }

    //top 10 artistas con mas oyentes mensuales
    @GetMapping("/top")
    public List<ArtistaResponse> top10() {
        return artistaRepository.findTop10ByOrderByOyentesMensualesDesc()
                .stream().map(ArtistaResponse::from).toList();
    }

    //CRUD de artista
    @GetMapping("/{id}")
    public ArtistaResponse obtener(@PathVariable Long id) {
        return ArtistaResponse.from(buscar(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ArtistaResponse crear(@Valid @RequestBody ArtistaRequest req) {
        Artista a = new Artista();
        aplicar(a, req);
        return ArtistaResponse.from(artistaRepository.save(a));
    }

    @PutMapping("/{id}")
    public ArtistaResponse actualizar(@PathVariable Long id, @Valid @RequestBody ArtistaRequest req) {
        Artista a = buscar(id);
        aplicar(a, req);
        return ArtistaResponse.from(artistaRepository.save(a));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        artistaRepository.delete(buscar(id));
    }

    private Artista buscar(Long id) {
        return artistaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artista no encontrado"));
    }

    private void aplicar(Artista a, ArtistaRequest req) {
        a.setNombre_artista(req.nombreArtista());
        a.setGenero_musica(req.generoMusica());
        a.setFoto(req.foto());
        a.setOyentes_mensuales(req.oyentesMensuales());
    }
}