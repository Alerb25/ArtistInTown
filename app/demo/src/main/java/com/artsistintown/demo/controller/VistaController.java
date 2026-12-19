package com.artsistintown.demo.controller;

import static com.artsistintown.demo.controller.VistaModelo.usuarioId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.artsistintown.demo.dto.ArtistaConConciertos;
import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.ConciertoResponse;
import com.artsistintown.demo.dto.EntradaRequest;
import com.artsistintown.demo.dto.RegistroForm;
import com.artsistintown.demo.security.Permisos;
import com.artsistintown.demo.service.ArtistaService;
import com.artsistintown.demo.service.ConciertoService;
import com.artsistintown.demo.service.EntradaService;
import com.artsistintown.demo.service.UsuarioService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Paginas publicas del frontend (plantillas Thymeleaf de src/main/resources/templates)
 * y las acciones de un usuario con sesion: conseguir o cancelar entradas y seguir artistas.
 * Las acciones son formularios POST que redirigen de vuelta a la pagina con un mensaje.
 */
@Controller
@RequiredArgsConstructor
public class VistaController {

    private static final int POR_PAGINA = 9;
    private static final int MAX_RESULTADOS_ARTISTAS = 24;

    private final ConciertoService conciertoService;
    private final EntradaService entradaService;
    private final UsuarioService usuarioService;
    private final ArtistaService artistaService;
    private final Permisos permisos;

    @Value("${artistas.por-defecto:12}")
    private int artistasPorDefecto;

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("conciertos", conciertoService.proximos(3));
        model.addAttribute("artistas", conciertoService.artistasConProximos(3));
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("form", new RegistroForm());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("form") RegistroForm form, BindingResult errores,
            Model model, RedirectAttributes flash) {
        if (errores.hasErrors()) {
            return "registro";
        }
        try {
            usuarioService.registrar(form.getNombreUsuario(), form.getEmail(), form.getPassword());
        } catch (ResponseStatusException e) {
            model.addAttribute("error", e.getReason());
            return "registro";
        }
        flash.addFlashAttribute("exito", "Cuenta creada. Ya puedes iniciar sesión con tu correo y contraseña.");
        return "redirect:/login";
    }

    // sin fecha "desde" se muestran los conciertos a partir de hoy
    @GetMapping("/conciertos")
    public String conciertos(@RequestParam(required = false) String artista,
            @RequestParam(required = false) String ciudad,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "fecha") String orden,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        LocalDate desdeAplicado = desde != null ? desde : LocalDate.now();
        Pageable pageable = PageRequest.of(Math.max(page, 0), POR_PAGINA, orden(orden));
        model.addAttribute("pagina",
                conciertoService.filtrar(ciudad, null, artista, desdeAplicado, hasta, pageable));
        model.addAttribute("artista", artista);
        model.addAttribute("ciudad", ciudad);
        model.addAttribute("desde", desdeAplicado);
        model.addAttribute("hasta", hasta);
        model.addAttribute("orden", orden);
        return "conciertos";
    }

    @GetMapping("/conciertos/{id}")
    public String concierto(@PathVariable Long id, Authentication auth, Model model) {
        ConciertoResponse concierto = conciertoService.obtener(id);
        model.addAttribute("concierto", concierto);
        model.addAttribute("artista", artistaOpcional(concierto.artistaId()));
        model.addAttribute("asistentes", conciertoService.asistentes(id));
        model.addAttribute("pasado", concierto.fecha().isBefore(LocalDate.now()));
        Long yo = usuarioId(auth);
        model.addAttribute("miEntrada", yo == null ? null : entradaService.deUsuarioYConcierto(yo, id).orElse(null));
        return "concierto-detalle";
    }

    @PostMapping("/conciertos/{id}/entrada")
    public String conseguirEntrada(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        try {
            entradaService.marcarAsistencia(new EntradaRequest(usuarioIdObligatorio(auth), id));
            flash.addFlashAttribute("exito", "¡Entrada confirmada! Tienes el código de tu entrada en esta página.");
        } catch (ResponseStatusException e) {
            flash.addFlashAttribute("error", e.getReason());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "Ya tienes entrada para este concierto");
        }
        return "redirect:/conciertos/" + id;
    }

    @PostMapping("/entradas/{id}/cancelar")
    public String cancelarEntrada(@PathVariable Long id, @RequestParam(required = false) String volver,
            Authentication auth, RedirectAttributes flash) {
        if (!permisos.entrada(auth, id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entradaService.cancelar(id);
        flash.addFlashAttribute("exito", "Entrada cancelada");
        return "redirect:" + rutaSegura(volver, "/mi-cuenta");
    }

    // busqueda enviada (o pagina recargada): nombre exacto en TheAudioDB y parte del nombre en el catalogo
    @GetMapping("/artistas")
    public String artistas(@RequestParam(required = false) String nombre, Authentication auth, Model model) {
        if (nombre != null && !nombre.isBlank()) {
            List<ArtistaResponse> resultados = new ArrayList<>();
            String errorApi = null;
            try {
                resultados.addAll(artistaService.buscarPorNombre(nombre));
            } catch (ResponseStatusException e) {
                errorApi = e.getReason();
            }
            agregarSinRepetir(resultados, artistaService.buscarEnCatalogo(nombre, MAX_RESULTADOS_ARTISTAS));
            // el fallo de TheAudioDB solo se avisa si el catalogo tampoco encuentra nada
            if (resultados.isEmpty() && errorApi != null) {
                model.addAttribute("error", errorApi);
            }
            model.addAttribute("resultados", resultados);
        } else {
            modeloInicialArtistas(model);
        }
        model.addAttribute("nombre", nombre);
        model.addAttribute("seguidos", seguidos(auth));
        return "artistas";
    }

    // panel de artistas que se pide mientras se escribe en el buscador: solo consulta el catalogo
    @GetMapping("/artistas/resultados")
    public String resultadosArtistas(@RequestParam(required = false) String nombre, Authentication auth,
            Model model) {
        model.addAttribute("nombre", nombre);
        model.addAttribute("seguidos", seguidos(auth));
        if (nombre == null || nombre.isBlank()) {
            modeloInicialArtistas(model);
            return "artistas :: inicial";
        }
        model.addAttribute("resultados", artistaService.buscarEnCatalogo(nombre, MAX_RESULTADOS_ARTISTAS));
        model.addAttribute("soloCatalogo", true);
        return "artistas :: resultados";
    }

    // sin busqueda: artistas con conciertos proximos y artistas del catalogo
    private void modeloInicialArtistas(Model model) {
        List<ArtistaConConciertos> deGira = conciertoService.artistasConProximos(12);
        model.addAttribute("artistas", deGira);
        model.addAttribute("fotos", artistaService.fotos(deGira.stream().map(ArtistaConConciertos::artistaId).toList()));
        model.addAttribute("catalogo", artistaService.catalogo(artistasPorDefecto));
    }

    private static void agregarSinRepetir(List<ArtistaResponse> lista, List<ArtistaResponse> otros) {
        Set<String> ids = new HashSet<>();
        lista.forEach(a -> ids.add(a.artistaId()));
        otros.stream().filter(a -> ids.add(a.artistaId())).forEach(lista::add);
    }

    private Set<String> seguidos(Authentication auth) {
        Long yo = usuarioId(auth);
        return yo == null ? Set.of() : favoritosIds(yo);
    }

    // los ids de artista son los de TheAudioDB
    @GetMapping("/artistas/{id}")
    public String artista(@PathVariable String id, Authentication auth, Model model) {
        model.addAttribute("artista", artistaService.buscarPorId(id));
        model.addAttribute("conciertos", conciertoService.proximosDeArtista(id));
        model.addAttribute("seguidores", usuarioService.seguidores(id));
        Long yo = usuarioId(auth);
        model.addAttribute("siguiendo", yo != null && favoritosIds(yo).contains(id));
        return "artista-detalle";
    }

    @PostMapping("/artistas/{id}/seguir")
    public String seguir(@PathVariable String id, @RequestParam(required = false) String volver,
            Authentication auth, RedirectAttributes flash) {
        try {
            usuarioService.seguir(usuarioIdObligatorio(auth), id);
            flash.addFlashAttribute("exito", "Ahora sigues a este artista");
        } catch (ResponseStatusException e) {
            flash.addFlashAttribute("error", e.getReason());
        }
        return "redirect:" + rutaSegura(volver, "/artistas/" + id);
    }

    @PostMapping("/artistas/{id}/dejar-de-seguir")
    public String dejarDeSeguir(@PathVariable String id, @RequestParam(required = false) String volver,
            Authentication auth, RedirectAttributes flash) {
        usuarioService.dejarDeSeguir(usuarioIdObligatorio(auth), id);
        flash.addFlashAttribute("exito", "Has dejado de seguir a este artista");
        return "redirect:" + rutaSegura(volver, "/artistas/" + id);
    }

    @GetMapping("/mi-cuenta")
    public String miCuenta(Authentication auth, Model model) {
        Long yo = usuarioIdObligatorio(auth);
        model.addAttribute("entradas",
                entradaService.deUsuario(yo, Pageable.unpaged(Sort.by("concierto.fecha"))).getContent());
        try {
            model.addAttribute("favoritos", usuarioService.favoritos(yo));
        } catch (ResponseStatusException e) {
            model.addAttribute("favoritos", List.of());
            model.addAttribute("error", "No se han podido cargar tus artistas favoritos: " + e.getReason());
        }
        return "mi-cuenta";
    }

    private ArtistaResponse artistaOpcional(String artistaId) {
        try {
            return artistaService.buscarPorId(artistaId);
        } catch (ResponseStatusException e) {
            // la pagina del concierto se muestra aunque TheAudioDB no responda
            return null;
        }
    }

    private Set<String> favoritosIds(Long usuarioId) {
        try {
            return Set.copyOf(usuarioService.buscar(usuarioId).getFavoritos());
        } catch (ResponseStatusException e) {
            return Set.of();
        }
    }

    private static Long usuarioIdObligatorio(Authentication auth) {
        Long id = usuarioId(auth);
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return id;
    }

    private static Sort orden(String orden) {
        return switch (orden) {
            case "precioAsc" -> Sort.by("precio", "fecha");
            case "precioDesc" -> Sort.by(Sort.Order.desc("precio"), Sort.Order.asc("fecha"));
            default -> Sort.by("fecha", "conciertoId");
        };
    }

    // solo rutas de esta web: evita redirigir a otro sitio con ?volver=https://...
    static String rutaSegura(String volver, String porDefecto) {
        if (volver == null || !volver.startsWith("/") || volver.startsWith("//") || volver.contains("\\")) {
            return porDefecto;
        }
        return volver;
    }
}
