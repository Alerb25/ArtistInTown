package com.artsistintown.demo.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.UsuarioRequest;
import com.artsistintown.demo.dto.UsuarioResponse;
import com.artsistintown.demo.model.Artista;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final ArtistaService artistaService;

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listar(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(UsuarioResponse::from);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.from(buscar(id));
    }

    public UsuarioResponse crear(UsuarioRequest req) {
        validarRol(req.rol());
        if (usuarioRepository.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");
        }
        Usuario u = new Usuario();
        aplicar(u, req);
        return UsuarioResponse.from(usuarioRepository.save(u));
    }

    public UsuarioResponse actualizar(Long id, UsuarioRequest req) {
        validarRol(req.rol());
        Usuario u = buscar(id);
        // el email es clave unica: no puede coincidir con el de otro usuario
        if (!u.getEmail().equalsIgnoreCase(req.email()) && usuarioRepository.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");
        }
        aplicar(u, req);
        return UsuarioResponse.from(usuarioRepository.save(u));
    }

    public void eliminar(Long id) {
        usuarioRepository.delete(buscar(id));
    }

    // Favoritos: seguir o dejar de seguir artistas

    @Transactional(readOnly = true)
    public List<ArtistaResponse> favoritos(Long id) {
        return buscar(id).getFavoritos().stream().map(ArtistaResponse::from).toList();
    }

    public void seguir(Long id, Long artistaId) {
        Usuario u = buscar(id);
        Artista a = artistaService.buscar(artistaId);
        u.getFavoritos().add(a);
    }

    public void dejarDeSeguir(Long id, Long artistaId) {
        buscar(id).getFavoritos().removeIf(a -> a.getArtistaId().equals(artistaId));
    }

    // usado tambien por EntradaService
    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private void validarRol(String rol) {
        if (!Usuario.ROLES.contains(rol)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol no válido. Permitidos: " + Usuario.ROLES);
        }
    }

    private void aplicar(Usuario u, UsuarioRequest req) {
        u.setNombreUsuario(req.nombreUsuario());
        u.setEmail(req.email());
        u.setRol(req.rol());
    }
}
