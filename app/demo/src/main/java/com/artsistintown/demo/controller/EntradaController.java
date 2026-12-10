package com.artsistintown.demo.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.EntradaRequest;
import com.artsistintown.demo.dto.EntradaResponse;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.model.Entrada;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.repository.EntradaRepository;
import com.artsistintown.demo.repository.UsuarioRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/entradas")
@RequiredArgsConstructor
@Transactional
public class EntradaController {

    private final EntradaRepository entradaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConciertoRepository conciertoRepository;

    // valida la entrada si el usuario y el concierto existen 
    //genera el cod UUID pal qrcode
    
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntradaResponse marcarAsistencia(@Valid @RequestBody EntradaRequest req) {
        Usuario usuario = usuarioRepository.findById(req.usuarioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El usuario no existe"));
        Concierto concierto = conciertoRepository.findById(req.conciertoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El concierto no existe"));

        if (entradaRepository.existsByUsuarioUsuarioIdAndConciertoConciertoId(
                usuario.getUsuarioId(), concierto.getConciertoId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya tienes entrada para este concierto");
        }

        Entrada e = new Entrada();
        e.setUsuario(usuario);
        e.setConcierto(concierto);
        e.setCodigoEntrada(generarCodigo());
        return EntradaResponse.from(entradaRepository.save(e));
    }

    //CRUD
    //tb permite consiltar una entrada, ver todas las entradas de un usuario y cancelarla
    @GetMapping("/{id}")
    public EntradaResponse obtener(@PathVariable Long id) {
        return EntradaResponse.from(buscar(id));
    }

    @GetMapping("/usuario/{usuarioId}")
    public Page<EntradaResponse> deUsuario(@PathVariable Long usuarioId, Pageable pageable) {
        return entradaRepository.findByUsuarioUsuarioId(usuarioId, pageable).map(EntradaResponse::from);
    }

    // Cancelar asistencia
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable Long id) {
        entradaRepository.delete(buscar(id));
    }

    private Entrada buscar(Long id) {
        return entradaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entrada no encontrada"));
    }

    private String generarCodigo() {
        String codigo;
        do {
            codigo = UUID.randomUUID().toString();
        } while (entradaRepository.existsByCodigoEntrada(codigo));
        return codigo;
    }
}