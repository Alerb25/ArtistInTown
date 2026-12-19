package com.artsistintown.demo.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.EntradaRequest;
import com.artsistintown.demo.dto.EntradaResponse;
import com.artsistintown.demo.email.EntradaCreadaEvent;
import com.artsistintown.demo.model.AccionAdmin;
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
    private final ApplicationEventPublisher eventos;
    private final LogAdminService logAdmin;

    // valida que el usuario y el concierto existan, que no haya entrada repetida
    // y genera el codigo UUID para el QR
    public EntradaResponse marcarAsistencia(EntradaRequest req) {
        Usuario usuario = usuarioRepository.findById(req.usuarioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El usuario no existe"));
        Concierto concierto = conciertoRepository.findById(req.conciertoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El concierto no existe"));

        if (concierto.getFecha().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El concierto ya se ha celebrado");
        }
        if (entradaRepository.existsByUsuarioUsuarioIdAndConciertoConciertoId(
                usuario.getUsuarioId(), concierto.getConciertoId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya tienes entrada para este concierto");
        }

        Entrada e = new Entrada();
        e.setUsuario(usuario);
        e.setConcierto(concierto);
        e.setCodigoEntrada(generarCodigo());
        Entrada guardada = entradaRepository.save(e);
        // un administrador que consigue entrada para si mismo no hace una accion de administracion
        if (logAdmin.adminActual().filter(usuario.getUsuarioId()::equals).isEmpty()) {
            logAdmin.registrar(AccionAdmin.ENTRADA_CREADA, guardada.getEntradaId(), describir(guardada));
        }

        // el email de confirmacion se envia cuando se confirma la transaccion
        eventos.publishEvent(new EntradaCreadaEvent(usuario.getEmail(), usuario.getNombreUsuario(),
                concierto.getNombreArtista(), concierto.getFecha(), concierto.getCiudad(),
                concierto.getRecinto(), guardada.getCodigoEntrada()));
        return EntradaResponse.from(guardada);
    }

    @Transactional(readOnly = true)
    public EntradaResponse obtener(Long id) {
        return EntradaResponse.from(buscar(id));
    }

    @Transactional(readOnly = true)
    public Page<EntradaResponse> deUsuario(Long usuarioId, Pageable pageable) {
        return entradaRepository.findByUsuarioUsuarioId(usuarioId, pageable).map(EntradaResponse::from);
    }

    // entrada del usuario para ese concierto, si la tiene
    @Transactional(readOnly = true)
    public Optional<EntradaResponse> deUsuarioYConcierto(Long usuarioId, Long conciertoId) {
        return entradaRepository.findByUsuarioUsuarioIdAndConciertoConciertoId(usuarioId, conciertoId)
                .map(EntradaResponse::from);
    }

    @Transactional(readOnly = true)
    public List<EntradaResponse> ultimas() {
        return entradaRepository.findTop5ByOrderByEntradaIdDesc().stream().map(EntradaResponse::from).toList();
    }

    // id del usuario duenyo de la entrada; vacio si la entrada no existe
    @Transactional(readOnly = true)
    public Optional<Long> propietario(Long entradaId) {
        return entradaRepository.findById(entradaId).map(e -> e.getUsuario().getUsuarioId());
    }

    // cancelar asistencia
    public void cancelar(Long id) {
        Entrada e = buscar(id);
        entradaRepository.delete(e);
        // solo se registra si un administrador cancela la entrada de otro usuario
        if (logAdmin.adminActual().filter(e.getUsuario().getUsuarioId()::equals).isEmpty()) {
            logAdmin.registrar(AccionAdmin.ENTRADA_CANCELADA, id, describir(e));
        }
    }

    @Transactional(readOnly = true)
    public Entrada buscar(Long id) {
        return entradaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entrada no encontrada"));
    }

    // "Ana (ana@x.com) · Coldplay · 01/05/2030 · Madrid"
    private static String describir(Entrada e) {
        Usuario u = e.getUsuario();
        Concierto c = e.getConcierto();
        return u.getNombreUsuario() + " (" + u.getEmail() + ") · " + c.getNombreArtista() + " · "
                + c.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " · " + c.getCiudad();
    }

    private String generarCodigo() {
        String codigo;
        do {
            codigo = UUID.randomUUID().toString();
        } while (entradaRepository.existsByCodigoEntrada(codigo));
        return codigo;
    }
}
