package com.artsistintown.demo.controller;

import static com.artsistintown.demo.controller.VistaModelo.usuarioId;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.artsistintown.demo.dto.ConciertoForm;
import com.artsistintown.demo.dto.UsuarioForm;
import com.artsistintown.demo.model.AccionAdmin;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.service.ArtistaService;
import com.artsistintown.demo.service.ConciertoService;
import com.artsistintown.demo.service.EntradaService;
import com.artsistintown.demo.service.EstadisticasService;
import com.artsistintown.demo.service.LogAdminExportador;
import com.artsistintown.demo.service.LogAdminService;
import com.artsistintown.demo.service.UsuarioService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Paginas del panel de administracion. SecurityConfig ya exige el rol Administrador
 * en /admin/**.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminVistaController {

    private static final int POR_PAGINA = 10;
    private static final int POR_PAGINA_LOGS = 20;

    private final EstadisticasService estadisticas;
    private final UsuarioService usuarioService;
    private final ConciertoService conciertoService;
    private final EntradaService entradaService;
    private final ArtistaService artistaService;
    private final LogAdminService logAdminService;
    private final LogAdminExportador logAdminExportador;

    @GetMapping
    public String admin(Model model) {
        model.addAllAttributes(estadisticas.totales());
        model.addAttribute("ultimasEntradas", entradaService.ultimas());
        return "admin";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAllAttributes(estadisticas.totales());
        model.addAttribute("ultimasEntradas", entradaService.ultimas());
        return "admin/dashboard";
    }

    @GetMapping("/estadisticas")
    public String estadisticas(Model model) {
        model.addAllAttributes(estadisticas.totales());
        model.addAttribute("masSeguidos", estadisticas.masSeguidos(5));
        model.addAttribute("porMes", conciertoService.porMes());
        return "admin/estadisticas";
    }

    // ---- registro de acciones de administracion ----

    @GetMapping("/logs")
    public String logs(@RequestParam(required = false) AccionAdmin accion,
            @RequestParam(required = false) String busqueda,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("pagina", logAdminService.filtrar(accion, busqueda,
                PageRequest.of(Math.max(page, 0), POR_PAGINA_LOGS, Sort.by(Sort.Order.desc("logId")))));
        model.addAttribute("accion", accion);
        model.addAttribute("busqueda", busqueda);
        model.addAttribute("acciones", AccionAdmin.values());
        return "admin/logs";
    }

    // las exportaciones incluyen todos los logs que cumplen los filtros de la pagina, no solo los de una pagina
    @GetMapping("/logs/csv")
    public ResponseEntity<byte[]> exportarLogsCsv(@RequestParam(required = false) AccionAdmin accion,
            @RequestParam(required = false) String busqueda) {
        byte[] csv = logAdminExportador.csv(logAdminService.todos(accion, busqueda));
        return descarga(csv, new MediaType("text", "csv", StandardCharsets.UTF_8), "csv");
    }

    @GetMapping("/logs/pdf")
    public ResponseEntity<byte[]> exportarLogsPdf(@RequestParam(required = false) AccionAdmin accion,
            @RequestParam(required = false) String busqueda) {
        byte[] pdf = logAdminExportador.pdf(logAdminService.todos(accion, busqueda), filtros(accion, busqueda));
        return descarga(pdf, MediaType.APPLICATION_PDF, "pdf");
    }

    private static ResponseEntity<byte[]> descarga(byte[] contenido, MediaType tipo, String extension) {
        String nombre = "logs-admin-" + LocalDate.now() + "." + extension;
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .body(contenido);
    }

    // texto de los filtros aplicados para el PDF; null si no hay ninguno
    private static String filtros(AccionAdmin accion, String busqueda) {
        List<String> partes = new ArrayList<>();
        if (accion != null) {
            partes.add("acción \"" + accion.getEtiqueta() + "\"");
        }
        if (busqueda != null && !busqueda.isBlank()) {
            partes.add("búsqueda \"" + busqueda.trim() + "\"");
        }
        return partes.isEmpty() ? null : String.join(", ", partes);
    }

    // ---- usuarios ----

    @GetMapping("/usuarios")
    public String usuarios(@RequestParam(required = false) String busqueda,
            @RequestParam(required = false) String rol,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("pagina", usuarioService.filtrar(busqueda, rol,
                PageRequest.of(Math.max(page, 0), POR_PAGINA, Sort.by("usuarioId"))));
        model.addAttribute("busqueda", busqueda);
        model.addAttribute("rol", rol);
        model.addAttribute("roles", Usuario.ROLES);
        model.addAttribute("totalUsuarios", usuarioService.contar());
        model.addAttribute("totalAdministradores", usuarioService.contarPorRol("Administrador"));
        model.addAttribute("totalRegistrados", usuarioService.contarPorRol("Registrado"));
        model.addAttribute("totalInvitados", usuarioService.contarPorRol("Invitado"));
        return "admin-usuarios";
    }

    @GetMapping("/usuarios/{id}/editar")
    public String editarUsuario(@PathVariable Long id, Model model) {
        return formularioUsuario(id, UsuarioForm.from(usuarioService.obtener(id)), model);
    }

    @PostMapping("/usuarios/{id}")
    public String guardarUsuario(@PathVariable Long id, @Valid @ModelAttribute("form") UsuarioForm form,
            BindingResult errores, Model model, RedirectAttributes flash) {
        if (errores.hasErrors()) {
            return formularioUsuario(id, form, model);
        }
        try {
            usuarioService.actualizar(id, form.toRequest());
        } catch (ResponseStatusException e) {
            model.addAttribute("error", e.getReason());
            return formularioUsuario(id, form, model);
        }
        flash.addFlashAttribute("exito", "Usuario actualizado");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/eliminar")
    public String eliminarUsuario(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        if (id.equals(usuarioId(auth))) {
            flash.addFlashAttribute("error", "No puedes eliminar tu propia cuenta desde el panel");
            return "redirect:/admin/usuarios";
        }
        try {
            usuarioService.eliminar(id);
            flash.addFlashAttribute("exito", "Usuario eliminado");
        } catch (ResponseStatusException e) {
            flash.addFlashAttribute("error", e.getReason());
        }
        return "redirect:/admin/usuarios";
    }

    private String formularioUsuario(Long id, UsuarioForm form, Model model) {
        model.addAttribute("usuarioId", id);
        model.addAttribute("form", form);
        model.addAttribute("roles", Usuario.ROLES);
        return "admin/usuario-form";
    }

    // ---- conciertos ----

    @GetMapping("/conciertos")
    public String conciertos(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pagina", conciertoService.filtrar(null, null, null, null, null,
                PageRequest.of(Math.max(page, 0), POR_PAGINA, Sort.by(Sort.Order.desc("fecha")))));
        return "admin/conciertos";
    }

    // ?buscar= busca artistas en TheAudioDB para elegir su id; ?artistaId= lo rellena
    @GetMapping("/conciertos/nuevo")
    public String nuevoConcierto(@RequestParam(required = false) String buscar,
            @RequestParam(required = false) String artistaId, Model model) {
        ConciertoForm form = new ConciertoForm();
        form.setArtistaId(artistaId);
        return formularioConcierto(null, form, buscar, model);
    }

    @GetMapping("/conciertos/{id}/editar")
    public String editarConcierto(@PathVariable Long id, @RequestParam(required = false) String buscar,
            @RequestParam(required = false) String artistaId, Model model) {
        ConciertoForm form = ConciertoForm.from(conciertoService.obtener(id));
        if (artistaId != null && !artistaId.isBlank()) {
            form.setArtistaId(artistaId);
        }
        return formularioConcierto(id, form, buscar, model);
    }

    @PostMapping("/conciertos")
    public String crearConcierto(@Valid @ModelAttribute("form") ConciertoForm form, BindingResult errores,
            Model model, RedirectAttributes flash) {
        return guardarConcierto(null, form, errores, model, flash);
    }

    @PostMapping("/conciertos/{id}")
    public String actualizarConcierto(@PathVariable Long id, @Valid @ModelAttribute("form") ConciertoForm form,
            BindingResult errores, Model model, RedirectAttributes flash) {
        return guardarConcierto(id, form, errores, model, flash);
    }

    @PostMapping("/conciertos/{id}/eliminar")
    public String eliminarConcierto(@PathVariable Long id, RedirectAttributes flash) {
        try {
            conciertoService.eliminar(id);
            flash.addFlashAttribute("exito", "Concierto eliminado");
        } catch (ResponseStatusException e) {
            flash.addFlashAttribute("error", e.getReason());
        }
        return "redirect:/admin/conciertos";
    }

    private String guardarConcierto(Long id, ConciertoForm form, BindingResult errores, Model model,
            RedirectAttributes flash) {
        if (errores.hasErrors()) {
            return formularioConcierto(id, form, null, model);
        }
        try {
            if (id == null) {
                conciertoService.crear(form.toRequest());
            } else {
                conciertoService.actualizar(id, form.toRequest());
            }
        } catch (ResponseStatusException e) {
            model.addAttribute("error", e.getReason());
            return formularioConcierto(id, form, null, model);
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Los datos no son válidos para la base de datos");
            return formularioConcierto(id, form, null, model);
        }
        flash.addFlashAttribute("exito", id == null ? "Concierto creado" : "Concierto actualizado");
        return "redirect:/admin/conciertos";
    }

    private String formularioConcierto(Long id, ConciertoForm form, String buscar, Model model) {
        model.addAttribute("conciertoId", id);
        model.addAttribute("form", form);
        model.addAttribute("buscar", buscar);
        if (buscar != null && !buscar.isBlank()) {
            try {
                model.addAttribute("resultados", artistaService.buscarPorNombre(buscar));
            } catch (ResponseStatusException e) {
                model.addAttribute("resultados", List.of());
                model.addAttribute("error", e.getReason());
            }
        }
        return "admin/concierto-form";
    }
}
