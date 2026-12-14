package com.artsistintown.demo.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.ConciertoRequest;
import com.artsistintown.demo.dto.ConciertoResponse;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.repository.ConciertoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ConciertoService {

    private final ConciertoRepository conciertoRepository;
    private final ArtistaService artistaService;

    // lista conciertos, filtrando por ciudad o por artista
    @Transactional(readOnly = true)
    public Page<ConciertoResponse> listar(String ciudad, String artistaId, Pageable pageable) {
        Page<Concierto> page;
        if (ciudad != null && !ciudad.isBlank()) {
            page = conciertoRepository.findByCiudadIgnoreCase(ciudad, pageable);
        } else if (artistaId != null && !artistaId.isBlank()) {
            page = conciertoRepository.findByArtistaId(artistaId, pageable);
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
        ArtistaResponse artista = artistaService.buscarPorId(req.artistaId());
        c.setArtistaId(artista.artistaId());
        c.setNombreArtista(artista.nombreArtista());
        c.setFecha(req.fecha());
        c.setCiudad(req.ciudad());
        c.setRecinto(req.recinto());
        c.setPrecio(req.precio());
    }
}
