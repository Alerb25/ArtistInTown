package com.artsistintown.demo.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.EntradaRequest;
import com.artsistintown.demo.dto.EntradaResponse;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.model.Entrada;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.repository.EntradaRepository;
import com.artsistintown.demo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class EntradaService {

    private final EntradaRepository entradaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConciertoRepository conciertoRepository;

    // valida que el usuario y el concierto existan, que no haya entrada repetida
    // y genera el codigo UUID para el QR
    public EntradaResponse marcarAsistencia(EntradaRequest req) {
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

    @Transactional(readOnly = true)
    public EntradaResponse obtener(Long id) {
        return EntradaResponse.from(buscar(id));
    }

    @Transactional(readOnly = true)
    public Page<EntradaResponse> deUsuario(Long usuarioId, Pageable pageable) {
        return entradaRepository.findByUsuarioUsuarioId(usuarioId, pageable).map(EntradaResponse::from);
    }

    // cancelar asistencia
    public void cancelar(Long id) {
        entradaRepository.delete(buscar(id));
    }

    @Transactional(readOnly = true)
    public Entrada buscar(Long id) {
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
