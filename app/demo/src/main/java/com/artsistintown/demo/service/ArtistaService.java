package com.artsistintown.demo.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaRequest;
import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.model.Artista;
import com.artsistintown.demo.repository.ArtistaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ArtistaService {

    private final ArtistaRepository artistaRepository;

    // lista artistas, filtrando por genero si se indica
    @Transactional(readOnly = true)
    public Page<ArtistaResponse> listar(String genero, Pageable pageable) {
        Page<Artista> page = (genero == null || genero.isBlank())
                ? artistaRepository.findAll(pageable)
                : artistaRepository.findByGeneroMusicaIgnoreCase(genero, pageable);
        return page.map(ArtistaResponse::from);
    }

    // top 10 artistas con mas oyentes mensuales
    @Transactional(readOnly = true)
    public List<ArtistaResponse> top10() {
        return artistaRepository.findTop10ByOrderByOyentesMensualesDesc()
                .stream().map(ArtistaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ArtistaResponse obtener(Long id) {
        return ArtistaResponse.from(buscar(id));
    }

    public ArtistaResponse crear(ArtistaRequest req) {
        Artista a = new Artista();
        aplicar(a, req);
        return ArtistaResponse.from(artistaRepository.save(a));
    }

    public ArtistaResponse actualizar(Long id, ArtistaRequest req) {
        Artista a = buscar(id);
        aplicar(a, req);
        return ArtistaResponse.from(artistaRepository.save(a));
    }

    public void eliminar(Long id) {
        artistaRepository.delete(buscar(id));
    }

    // usado tambien por otros services (conciertos, favoritos)
    @Transactional(readOnly = true)
    public Artista buscar(Long id) {
        return artistaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artista no encontrado"));
    }

    private void aplicar(Artista a, ArtistaRequest req) {
        a.setNombreArtista(req.nombreArtista());
        a.setGeneroMusica(req.generoMusica());
        a.setFoto(req.foto());
        a.setOyentesMensuales(req.oyentesMensuales());
    }
}
