package com.artsistintown.demo.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ConciertoRequest;
import com.artsistintown.demo.dto.ConciertoResponse;
import com.artsistintown.demo.model.Artista;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.repository.ArtistaRepository;
import com.artsistintown.demo.repository.ConciertoRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/conciertos")
@RequiredArgsConstructor
@Transactional
public class ConciertoController {

    private final ConciertoRepository conciertoRepository;
    private final ArtistaRepository artistaRepository;

    //filtra o por ciudad o por artista
    @GetMapping
    public Page<ConciertoResponse> listar(@RequestParam(required = false) String ciudad,
                                          @RequestParam(required = false) Long artistaId,
                                          Pageable pageable) {
        Page<Concierto> page;
        if (ciudad != null && !ciudad.isBlank()) {
            page = conciertoRepository.findByCiudadIgnoreCase(ciudad, pageable);
        } else if (artistaId != null) {
            page = conciertoRepository.findByArtistaArtistaId(artistaId, pageable);
        } else {
            page = conciertoRepository.findAll(pageable);
        }
        return page.map(ConciertoResponse::from);
    }

    //CRUD de concierto
    @GetMapping("/{id}")
    public ConciertoResponse obtener(@PathVariable Long id) {
        return ConciertoResponse.from(buscar(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConciertoResponse crear(@Valid @RequestBody ConciertoRequest req) {
        Concierto c = new Concierto();
        aplicar(c, req);
        return ConciertoResponse.from(conciertoRepository.save(c));
    }

    @PutMapping("/{id}")
    public ConciertoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ConciertoRequest req) {
        Concierto c = buscar(id);
        aplicar(c, req);
        return ConciertoResponse.from(conciertoRepository.save(c));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        conciertoRepository.delete(buscar(id));
    }

    private Concierto buscar(Long id) {
        return conciertoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Concierto no encontrado"));
    }

    private void aplicar(Concierto c, ConciertoRequest req) {
        Artista artista = artistaRepository.findById(req.artistaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El artista no existe"));
        c.setFecha(req.fecha());
        c.setCiudad(req.ciudad());
        c.setRecinto(req.recinto());
        c.setPrecio(req.precio());
        c.setArtista(artista);
    }
}