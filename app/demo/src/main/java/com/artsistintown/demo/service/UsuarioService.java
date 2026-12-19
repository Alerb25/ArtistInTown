package com.artsistintown.demo.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.ArtistaSeguido;
import com.artsistintown.demo.dto.UsuarioRequest;
import com.artsistintown.demo.dto.UsuarioResponse;
import com.artsistintown.demo.model.AccionAdmin;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.EntradaRepository;
import com.artsistintown.demo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final EntradaRepository entradaRepository;
    private final ArtistaService artistaService;
    private final PasswordEncoder passwordEncoder;
    private final LogAdminService logAdmin;

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listar(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(UsuarioResponse::from);
    }

    // buscador del panel de administracion; los filtros vacios no se aplican
    @Transactional(readOnly = true)
    public Page<UsuarioResponse> filtrar(String texto, String rol, Pageable pageable) {
        String t = texto == null || texto.isBlank() ? null : texto.trim();
        String r = rol == null || rol.isBlank() ? null : rol;
        return usuarioRepository.filtrar(t, r, pageable).map(UsuarioResponse::from);
    }

    @Transactional(readOnly = true)
    public long contar() {
        return usuarioRepository.count();
    }

    @Transactional(readOnly = true)
    public long contarPorRol(String rol) {
        return usuarioRepository.countByRol(rol);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.from(buscar(id));
    }

    public UsuarioResponse crear(UsuarioRequest req) {
        validarRol(req.rol());
        if (usuarioRepository.existsByEmailIgnoreCase(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");
        }
        Usuario u = new Usuario();
        aplicar(u, req);
        Usuario guardado = usuarioRepository.save(u);
        logAdmin.registrar(AccionAdmin.USUARIO_CREADO, guardado.getUsuarioId(),
                describir(guardado) + " con rol " + guardado.getRol());
        return UsuarioResponse.from(guardado);
    }

    // alta desde el formulario de /registro: cuenta con correo y contraseña
    public UsuarioResponse registrar(String nombre, String email, String password) {
        String emailLimpio = email.trim();
        if (usuarioRepository.existsByEmailIgnoreCase(emailLimpio)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una cuenta con ese correo. Inicia sesión con tu contraseña, Google o GitHub.");
        }
        Usuario u = new Usuario();
        u.setNombreUsuario(nombre.trim());
        u.setEmail(emailLimpio);
        u.setRol("Registrado");
        u.setPassword(passwordEncoder.encode(password));
        return UsuarioResponse.from(usuarioRepository.save(u));
    }

    // login social: devuelve el usuario con ese email o lo registra si es la primera vez
    public Usuario obtenerOCrear(String email, String nombre) {
        return usuarioRepository.findByEmailIgnoreCase(email).map(u -> {
            // El registro con contraseña no comprueba que el correo sea de quien lo da: alguien
            // podria registrar el correo de otra persona antes que ella. Google o GitHub si lo
            // han verificado, asi que se anula esa contraseña para que solo entre su dueño.
            if (u.getPassword() != null) {
                u.setPassword(null);
                return usuarioRepository.save(u);
            }
            return u;
        }).orElseGet(() -> {
            String nombreUsuario = nombre == null || nombre.isBlank() ? email : nombre;
            Usuario u = new Usuario();
            // nombre_usuario es VARCHAR(50)
            u.setNombreUsuario(nombreUsuario.substring(0, Math.min(50, nombreUsuario.length())));
            u.setEmail(email);
            u.setRol("Registrado");
            return usuarioRepository.save(u);
        });
    }

    public UsuarioResponse actualizar(Long id, UsuarioRequest req) {
        validarRol(req.rol());
        Usuario u = buscar(id);
        // el email es clave unica (y MySQL lo compara sin distinguir mayusculas)
        if (!u.getEmail().equalsIgnoreCase(req.email()) && usuarioRepository.existsByEmailIgnoreCase(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");
        }
        String cambios = cambios(u, req);
        boolean cambiaRol = !u.getRol().equals(req.rol());
        aplicar(u, req);
        Usuario guardado = usuarioRepository.save(u);
        // un administrador editando su propio perfil sin cambiar su rol no es una accion de administracion
        boolean propio = logAdmin.adminActual().filter(id::equals).isPresent();
        if (!cambios.isEmpty() && (!propio || cambiaRol)) {
            logAdmin.registrar(AccionAdmin.USUARIO_EDITADO, id, describir(guardado) + ": " + cambios);
        }
        return UsuarioResponse.from(guardado);
    }

    public void eliminar(Long id) {
        Usuario u = buscar(id);
        // entrada.usuario_id es ON DELETE RESTRICT
        if (entradaRepository.existsByUsuarioUsuarioId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El usuario tiene entradas: cancélalas antes de eliminarlo");
        }
        usuarioRepository.delete(u);
        // si un administrador borra su propia cuenta no se registra
        if (logAdmin.adminActual().filter(id::equals).isEmpty()) {
            logAdmin.registrar(AccionAdmin.USUARIO_ELIMINADO, id, describir(u) + " con rol " + u.getRol());
        }
    }

    // Favoritos: seguir o dejar de seguir artistas.
    // SUPPORTS en los que consultan TheAudioDB: no retienen una conexion a la BD
    // mientras esperan a la API externa

    @Transactional(propagation = Propagation.SUPPORTS)
    public List<ArtistaResponse> favoritos(Long id) {
        List<ArtistaResponse> resultado = new ArrayList<>();
        for (String artistaId : buscar(id).getFavoritos()) {
            resultado.add(artistaService.buscarPorId(artistaId));
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public long seguidores(String artistaId) {
        return usuarioRepository.contarSeguidores(artistaId);
    }

    @Transactional(readOnly = true)
    public List<ArtistaSeguido> masSeguidos(int cuantos) {
        return usuarioRepository.masSeguidos(Limit.of(cuantos));
    }

    @Transactional(propagation = Propagation.SUPPORTS)
    public void seguir(Long id, String artistaId) {
        artistaService.buscarPorId(artistaId);
        Usuario u = buscar(id);
        u.getFavoritos().add(artistaId);
        usuarioRepository.save(u);
    }

    public void dejarDeSeguir(Long id, String artistaId) {
        buscar(id).getFavoritos().remove(artistaId);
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

    private static String describir(Usuario u) {
        return u.getNombreUsuario() + " (" + u.getEmail() + ")";
    }

    // "nombre: Ana → Ana B; rol: Registrado → Invitado"; vacio si no cambia nada
    private static String cambios(Usuario u, UsuarioRequest req) {
        List<String> cambios = new ArrayList<>();
        if (!u.getNombreUsuario().equals(req.nombreUsuario())) {
            cambios.add("nombre: " + u.getNombreUsuario() + " → " + req.nombreUsuario());
        }
        if (!u.getEmail().equals(req.email())) {
            cambios.add("email: " + u.getEmail() + " → " + req.email());
        }
        if (!u.getRol().equals(req.rol())) {
            cambios.add("rol: " + u.getRol() + " → " + req.rol());
        }
        return String.join("; ", cambios);
    }

    private void aplicar(Usuario u, UsuarioRequest req) {
        u.setNombreUsuario(req.nombreUsuario());
        u.setEmail(req.email());
        u.setRol(req.rol());
    }
}
