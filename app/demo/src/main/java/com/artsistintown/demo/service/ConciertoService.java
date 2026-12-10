package com.artsistintown.demo.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ConciertoRequest;
import com.artsistintown.demo.dto.ConciertoResponse;
import com.artsistintown.demo.model.Artista;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.repository.ArtistaRepository;
import com.artsistintown.demo.repository.ConciertoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ConciertoService {

    private final ConciertoRepository conciertoRepository;
    private final ArtistaRepository artistaRepository;

    // lista conciertos, filtrando por ciudad o por artista
    @Transactional(readOnly = true)
    public Page<ConciertoResponse> listar(String ciudad, Long artistaId, Pageable pageable) {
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

    @Transactional(readOnly = true)
    public ConciertoResponse obtener(Long id) {
        return ConciertoResponse.from(buscar(id));
    }

    public ConciertoResponse crear(ConciertoRequest req) {
        Concierto c = new Concierto();
        aplicar(c, req);
        return ConciertoResponse.from(conciertoRepository.save(c));
    }

    public ConciertoResponse actualizar(Long id, ConciertoRequest req) {
        Concierto c = buscar(id);
        aplicar(c, req);
        return ConciertoResponse.from(conciertoRepository.save(c));
    }

    public void eliminar(Long id) {
        conciertoRepository.delete(buscar(id));
    }

    // usado tambien por EntradaService
    @Transactional(readOnly = true)
    public Concierto buscar(Long id) {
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
