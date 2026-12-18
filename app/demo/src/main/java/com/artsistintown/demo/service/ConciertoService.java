package com.artsistintown.demo.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaConConciertos;
import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.ConciertoRequest;
import com.artsistintown.demo.dto.ConciertoResponse;
import com.artsistintown.demo.dto.ConciertosPorMes;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.repository.EntradaRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ConciertoService {

    private final ConciertoRepository conciertoRepository;
    private final EntradaRepository entradaRepository;
    private final ArtistaService artistaService;

    // lista conciertos, filtrando por ciudad y/o por artista
    @Transactional(readOnly = true)
    public Page<ConciertoResponse> listar(String ciudad, String artistaId, Pageable pageable) {
        return filtrar(ciudad, artistaId, null, null, null, pageable);
    }

    // filtros del buscador del frontend; los vacios no se aplican
    @Transactional(readOnly = true)
    public Page<ConciertoResponse> filtrar(String ciudad, String artistaId, String nombreArtista,
            LocalDate desde, LocalDate hasta, Pageable pageable) {
        return conciertoRepository.filtrar(vacioANull(ciudad), vacioANull(artistaId), vacioANull(nombreArtista),
                desde, hasta, pageable).map(ConciertoResponse::from);
    }

    @Transactional(readOnly = true)
    public List<ConciertoResponse> proximos(int cuantos) {
        return conciertoRepository.findByFechaGreaterThanEqual(LocalDate.now(), Sort.by("fecha", "conciertoId"),
                Limit.of(cuantos)).stream().map(ConciertoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ConciertoResponse> proximosDeArtista(String artistaId) {
        return conciertoRepository.findByArtistaIdAndFechaGreaterThanEqualOrderByFechaAsc(artistaId, LocalDate.now())
                .stream().map(ConciertoResponse::from).toList();
    }

    // artistas con mas conciertos proximos
    @Transactional(readOnly = true)
    public List<ArtistaConConciertos> artistasConProximos(int cuantos) {
        return conciertoRepository.artistasConConciertosDesde(LocalDate.now(), Limit.of(cuantos));
    }

    @Transactional(readOnly = true)
    public List<ConciertosPorMes> porMes() {
        return conciertoRepository.conciertosPorMes();
    }

    @Transactional(readOnly = true)
    public long asistentes(Long conciertoId) {
        return entradaRepository.countByConciertoConciertoId(conciertoId);
    }

    @Transactional(readOnly = true)
    public ConciertoResponse obtener(Long id) {
        return ConciertoResponse.from(buscar(id));
    }

    // SUPPORTS: consulta TheAudioDB, asi que no abre una transaccion propia
    // (no retiene una conexion a la BD mientras espera a la API externa)
    @Transactional(propagation = Propagation.SUPPORTS)
    public ConciertoResponse crear(ConciertoRequest req) {
        Concierto c = new Concierto();
        aplicar(c, req);
        return ConciertoResponse.from(conciertoRepository.save(c));
    }

    @Transactional(propagation = Propagation.SUPPORTS)
    public ConciertoResponse actualizar(Long id, ConciertoRequest req) {
        Concierto c = buscar(id);
        aplicar(c, req);
        return ConciertoResponse.from(conciertoRepository.save(c));
    }

    public void eliminar(Long id) {
        Concierto c = buscar(id);
        // entrada.concierto_id es ON DELETE RESTRICT
        if (entradaRepository.existsByConciertoConciertoId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El concierto tiene entradas: no se puede eliminar");
        }
        conciertoRepository.delete(c);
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
        // nombre_artista es VARCHAR(100)
        String nombre = artista.nombreArtista() == null ? req.artistaId() : artista.nombreArtista();
        c.setNombreArtista(nombre.substring(0, Math.min(100, nombre.length())));
        c.setFecha(req.fecha());
        c.setCiudad(req.ciudad());
        c.setRecinto(req.recinto());
        c.setPrecio(req.precio());
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
