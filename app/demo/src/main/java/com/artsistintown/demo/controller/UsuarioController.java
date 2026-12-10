package com.artsistintown.demo.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.UsuarioRequest;
import com.artsistintown.demo.dto.UsuarioResponse;
import com.artsistintown.demo.model.Artista;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.ArtistaRepository;
import com.artsistintown.demo.repository.UsuarioRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Transactional
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final ArtistaRepository artistaRepository;

    //lista los usuarios
    @GetMapping
    public Page<UsuarioResponse> listar(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(UsuarioResponse::from);
    }

    //CRUD

    @GetMapping("/{id}")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return UsuarioResponse.from(buscar(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest req) {
        validarRol(req.rol());
        if (usuarioRepository.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");
        }
        Usuario u = new Usuario();
        aplicar(u, req);
        return UsuarioResponse.from(usuarioRepository.save(u));
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest req) {
        validarRol(req.rol());
        Usuario u = buscar(id);
        //valida si el email no esta repetido (dado a que es una clave unica)
        if (!u.getEmail().equalsIgnoreCase(req.email()) && usuarioRepository.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");
        }
        aplicar(u, req);
        return UsuarioResponse.from(usuarioRepository.save(u));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        usuarioRepository.delete(buscar(id));
    }

    //  Favoritos seguir o dejar de seguir artistas

    @GetMapping("/{id}/favoritos")
    public List<ArtistaResponse> favoritos(@PathVariable Long id) {
        return buscar(id).getFavoritos().stream().map(ArtistaResponse::from).toList();
    }

    @PostMapping("/{id}/favoritos/{artistaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void seguir(@PathVariable Long id, @PathVariable Long artistaId) {
        Usuario u = buscar(id);
        Artista a = artistaRepository.findById(artistaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artista no encontrado"));
        u.getFavoritos().add(a);
    }

    @DeleteMapping("/{id}/favoritos/{artistaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dejarDeSeguir(@PathVariable Long id, @PathVariable Long artistaId) {
        buscar(id).getFavoritos().removeIf(a -> a.getArtista_id().equals(artistaId));
    }

    private Usuario buscar(Long id) {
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