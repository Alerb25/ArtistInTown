package com.artsistintown.demo.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaPopular;
import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.ArtistaSeguido;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.repository.EntradaRepository;
import com.artsistintown.demo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

// datos del panel de administracion
@Service
@RequiredArgsConstructor
public class EstadisticasService {

    private final UsuarioRepository usuarioRepository;
    private final ConciertoRepository conciertoRepository;
    private final EntradaRepository entradaRepository;
    private final UsuarioService usuarioService;
    private final ArtistaService artistaService;

    @Transactional(readOnly = true)
    public Map<String, Long> totales() {
        return Map.of(
                "totalUsuarios", usuarioRepository.count(),
                "totalArtistas", conciertoRepository.contarArtistas(),
                "totalConciertos", conciertoRepository.count(),
                "totalAsistencias", entradaRepository.count());
    }

    // los favoritos solo guardan el id de TheAudioDB: el nombre y el genero se piden a la API
    // y, si no responde, se usa el nombre guardado en algun concierto del artista
    public List<ArtistaPopular> masSeguidos(int cuantos) {
        return usuarioService.masSeguidos(cuantos).stream().map(this::resolver).toList();
    }

    private ArtistaPopular resolver(ArtistaSeguido s) {
        try {
            ArtistaResponse a = artistaService.buscarPorId(s.artistaId());
            return new ArtistaPopular(s.artistaId(), a.nombreArtista(), a.generoMusica(), s.seguidores());
        } catch (ResponseStatusException e) {
            String nombre = conciertoRepository.findFirstByArtistaId(s.artistaId())
                    .map(c -> c.getNombreArtista()).orElse(s.artistaId());
            return new ArtistaPopular(s.artistaId(), nombre, null, s.seguidores());
        }
    }
}
