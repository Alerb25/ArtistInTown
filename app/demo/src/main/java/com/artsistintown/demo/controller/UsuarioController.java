package com.artsistintown.demo.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.UsuarioRequest;
import com.artsistintown.demo.dto.UsuarioResponse;
import com.artsistintown.demo.service.UsuarioService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    // lista los usuarios
    @GetMapping
    @PreAuthorize("@permisos.admin(authentication)")
    public Page<UsuarioResponse> listar(Pageable pageable) {
        return usuarioService.listar(pageable);
    }

    // CRUD
    @GetMapping("/{id}")
    @PreAuthorize("@permisos.usuario(authentication, #id)")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return usuarioService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@permisos.admin(authentication)")
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest req) {
        return usuarioService.crear(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permisos.actualizarUsuario(authentication, #id, #req)")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest req) {
        return usuarioService.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@permisos.usuario(authentication, #id)")
    public void eliminar(@PathVariable Long id) {
        usuarioService.eliminar(id);
    }

    // Favoritos seguir o dejar de seguir artistas
    @GetMapping("/{id}/favoritos")
    @PreAuthorize("@permisos.usuario(authentication, #id)")
    public List<ArtistaResponse> favoritos(@PathVariable Long id) {
        return usuarioService.favoritos(id);
    }

    @PostMapping("/{id}/favoritos/{artistaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@permisos.usuario(authentication, #id)")
    public void seguir(@PathVariable Long id, @PathVariable String artistaId) {
        usuarioService.seguir(id, artistaId);
    }

    @DeleteMapping("/{id}/favoritos/{artistaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@permisos.usuario(authentication, #id)")
    public void dejarDeSeguir(@PathVariable Long id, @PathVariable String artistaId) {
        usuarioService.dejarDeSeguir(id, artistaId);
    }
}
