package com.artsistintown.demo.service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaConConciertos;
import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.model.Artista;
import com.artsistintown.demo.repository.ArtistaRepository;

import lombok.RequiredArgsConstructor;

/**
 * Artistas: se leen del catalogo local (tabla artista) y solo se consulta TheAudioDB
 * para los que aun no estan cargados o para buscar un nombre exacto. Todo lo que se
 * lee de TheAudioDB se guarda en el catalogo.
 */
@Service
@RequiredArgsConstructor
public class ArtistaService {

    private final TheAudioDbCliente api;
    private final ArtistaRepository artistaRepository;

    // busqueda por nombre exacto en TheAudioDB; los resultados pasan al catalogo
    public List<ArtistaResponse> buscarPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del artista es obligatorio");
        }
        List<ArtistaResponse> encontrados = api.buscarPorNombre(nombre);
        encontrados.forEach(this::guardar);
        return encontrados;
    }

    // busqueda por parte del nombre, solo en el catalogo (no consulta TheAudioDB)
    public List<ArtistaResponse> buscarEnCatalogo(String texto, int limite) {
        if (texto == null || texto.isBlank()) {
            return List.of();
        }
        return artistaRepository.buscarPorNombre(texto.trim(), Limit.of(limite)).stream()
                .map(ArtistaService::aRespuesta).toList();
    }

    public List<ArtistaResponse> catalogo(int limite) {
        return artistaRepository.findAllByOrderByNombreAsc(Limit.of(limite)).stream()
                .map(ArtistaService::aRespuesta).toList();
    }

    // foto de cada artista del catalogo que la tenga
    public Map<String, String> fotos(Collection<String> ids) {
        return artistaRepository.findAllById(ids).stream()
                .filter(a -> a.getFoto() != null)
                .collect(Collectors.toMap(Artista::getArtistaId, Artista::getFoto));
    }

    public ArtistaResponse buscarPorId(String id) {
        if (id == null || id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id externo del artista es obligatorio");
        }
        Optional<Artista> guardado = artistaRepository.findById(id);
        if (guardado.isPresent() && guardado.get().getActualizadoEn() != null) {
            return aRespuesta(guardado.get());
        }
        try {
            ArtistaResponse artista = api.buscarPorId(id).orElseThrow(
                    () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artista externo no encontrado"));
            guardar(artista);
            return artista;
        } catch (ResponseStatusException e) {
            // si TheAudioDB no responde se usa lo que haya en el catalogo (al menos el nombre)
            if (guardado.isPresent() && e.getStatusCode() != HttpStatus.NOT_FOUND) {
                return aRespuesta(guardado.get());
            }
            throw e;
        }
    }

    // --- mantenimiento del catalogo (ArtistaRefresco) ---

    // añade un artista conocido solo por id y nombre; se completa al actualizarlo
    public void registrar(String id, String nombre) {
        if (!artistaRepository.existsById(id)) {
            guardarSinConflictos(new Artista(id, recortar(nombre, 100)));
        }
    }

    public int incorporarDeConciertos() {
        List<ArtistaConConciertos> nuevos = artistaRepository.deConciertosSinCatalogo();
        nuevos.forEach(a -> registrar(a.artistaId(), a.nombreArtista()));
        return nuevos.size();
    }

    public List<String> pendientesDeActualizar(LocalDateTime antesDe, int limite) {
        return artistaRepository.pendientesDeActualizar(antesDe, Limit.of(limite));
    }

    // vuelve a leer el artista de TheAudioDB
    public void actualizar(String id) {
        Optional<ArtistaResponse> leido = api.buscarPorId(id);
        if (leido.isPresent()) {
            guardar(leido.get());
        } else {
            // TheAudioDB ya no lo tiene: se conserva y se marca para no reintentarlo en cada ronda
            artistaRepository.findById(id).ifPresent(a -> {
                a.setActualizadoEn(LocalDateTime.now());
                guardarSinConflictos(a);
            });
        }
    }

    private void guardar(ArtistaResponse r) {
        if (r.artistaId() == null || r.nombreArtista() == null) {
            return;
        }
        Artista a = artistaRepository.findById(r.artistaId()).orElseGet(Artista::new);
        a.setArtistaId(r.artistaId());
        a.setNombre(recortar(r.nombreArtista(), 100));
        a.setGenero(recortar(r.generoMusica(), 100));
        a.setPais(recortar(r.pais(), 100));
        a.setFoto(r.foto() != null && r.foto().length() <= 500 ? r.foto() : null);
        a.setBiografia(r.biografia());
        a.setVecesEnListas(r.vecesEnListas());
        a.setActualizadoEn(LocalDateTime.now());
        guardarSinConflictos(a);
    }

    // dos peticiones a la vez pueden intentar crear el mismo artista: basta con que gane una
    private void guardarSinConflictos(Artista a) {
        try {
            artistaRepository.save(a);
        } catch (DataIntegrityViolationException e) {
            // ya guardado por otra peticion
        }
    }

    private static String recortar(String texto, int max) {
        return texto == null || texto.length() <= max ? texto : texto.substring(0, max);
    }

    private static ArtistaResponse aRespuesta(Artista a) {
        return new ArtistaResponse(a.getArtistaId(), a.getNombre(), a.getGenero(), a.getFoto(),
                a.getBiografia(), a.getPais(), a.getVecesEnListas());
    }
}
