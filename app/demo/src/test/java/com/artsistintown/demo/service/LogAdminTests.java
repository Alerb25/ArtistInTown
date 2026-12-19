package com.artsistintown.demo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.EntradaRequest;
import com.artsistintown.demo.model.AccionAdmin;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.model.LogAdmin;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.repository.LogAdminRepository;
import com.artsistintown.demo.repository.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LogAdminTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UsuarioService usuarioService;
    @Autowired
    EntradaService entradaService;
    @Autowired
    UsuarioRepository usuarios;
    @Autowired
    ConciertoRepository conciertos;
    @Autowired
    LogAdminRepository logs;
    @Autowired
    PasswordEncoder passwordEncoder;
    @MockitoBean
    ArtistaService artistaService;

    Usuario admin;
    Usuario ana;
    Long madrid;

    @BeforeEach
    void crearDatos() {
        admin = usuarioService.obtenerOCrear("admin@x.com", "Jefa");
        admin.setRol("Administrador");
        admin.setPassword(passwordEncoder.encode("secreta123"));
        usuarios.save(admin);
        ana = usuarioService.obtenerOCrear("ana@x.com", "Ana");

        Concierto c = new Concierto();
        c.setArtistaId("111");
        c.setNombreArtista("Coldplay");
        c.setFecha(LocalDate.now().plusDays(10));
        c.setCiudad("Madrid");
        c.setRecinto("Estadio");
        c.setPrecio(40);
        madrid = conciertos.save(c).getConciertoId();

        when(artistaService.buscarPorId(anyString()))
                .thenAnswer(inv -> new ArtistaResponse(inv.getArgument(0), "Artista " + inv.getArgument(0),
                        "Pop", null, "Bio", null, 0));
    }

    @Test
    void seRegistraLaEdicionDeUsuariosConLosCambios() throws Exception {
        mvc.perform(post("/admin/usuarios/" + ana.getUsuarioId()).with(comoAdmin()).with(csrf())
                .param("nombreUsuario", "Ana").param("email", "ana@x.com").param("rol", "Invitado"))
                .andExpect(redirectedUrl("/admin/usuarios"));

        LogAdmin log = unico(AccionAdmin.USUARIO_EDITADO);
        assertThat(log.getAdminId()).isEqualTo(admin.getUsuarioId());
        assertThat(log.getNombreAdmin()).isEqualTo("Jefa");
        assertThat(log.getEntidadId()).isEqualTo(ana.getUsuarioId());
        assertThat(log.getDetalle()).isEqualTo("Ana (ana@x.com): rol: Registrado → Invitado");
        assertThat(log.getFecha()).isNotNull();
    }

    @Test
    void seRegistraLaGestionDeConciertos() throws Exception {
        mvc.perform(post("/admin/conciertos").with(comoAdmin()).with(csrf())
                .param("artistaId", "222").param("fecha", "2030-05-01").param("ciudad", "Bilbao")
                .param("recinto", "BEC").param("precio", "25.5"))
                .andExpect(redirectedUrl("/admin/conciertos"));
        assertThat(unico(AccionAdmin.CONCIERTO_CREADO).getDetalle())
                .isEqualTo("Artista 222 · 01/05/2030 · BEC, Bilbao · 25,50 €");

        mvc.perform(post("/admin/conciertos/" + madrid + "/eliminar").with(comoAdmin()).with(csrf()))
                .andExpect(redirectedUrl("/admin/conciertos"));
        assertThat(unico(AccionAdmin.CONCIERTO_ELIMINADO).getEntidadId()).isEqualTo(madrid);
    }

    @Test
    void lasAccionesFallidasNoSeRegistran() throws Exception {
        entradaService.marcarAsistencia(new EntradaRequest(ana.getUsuarioId(), madrid));
        mvc.perform(post("/admin/usuarios/" + ana.getUsuarioId() + "/eliminar").with(comoAdmin()).with(csrf()))
                .andExpect(redirectedUrl("/admin/usuarios"));
        assertThat(logs.findAll()).isEmpty();
    }

    @Test
    void lasAccionesDeUsuariosNormalesNoSeRegistran() throws Exception {
        // Ana consigue y cancela su propia entrada
        mvc.perform(post("/conciertos/" + madrid + "/entrada").with(comoAna()).with(csrf()));
        Long entrada = entradaService.deUsuarioYConcierto(ana.getUsuarioId(), madrid).orElseThrow().entradaId();
        mvc.perform(post("/entradas/" + entrada + "/cancelar").with(comoAna()).with(csrf()));
        assertThat(entradaService.deUsuarioYConcierto(ana.getUsuarioId(), madrid)).isEmpty();

        assertThat(logs.findAll()).isEmpty();
    }

    @Test
    void cancelarLaEntradaDeOtroSiSeRegistra() throws Exception {
        Long entrada = entradaService.marcarAsistencia(new EntradaRequest(ana.getUsuarioId(), madrid)).entradaId();
        mvc.perform(post("/entradas/" + entrada + "/cancelar").with(comoAdmin()).with(csrf()));

        assertThat(unico(AccionAdmin.ENTRADA_CANCELADA).getDetalle()).startsWith("Ana (ana@x.com) · Coldplay");
    }

    @Test
    void elInicioDeSesionNoSeRegistra() throws Exception {
        mvc.perform(post("/login").with(csrf()).param("email", "admin@x.com").param("password", "secreta123"))
                .andExpect(redirectedUrl("/"));
        assertThat(logs.findAll()).isEmpty();
    }

    @Test
    void elPanelMuestraYFiltraElRegistro() throws Exception {
        mvc.perform(post("/admin/usuarios/" + ana.getUsuarioId()).with(comoAdmin()).with(csrf())
                .param("nombreUsuario", "Ana B").param("email", "ana@x.com").param("rol", "Registrado"));
        mvc.perform(post("/admin/conciertos/" + madrid + "/eliminar").with(comoAdmin()).with(csrf()));

        mvc.perform(get("/admin/logs").with(comoAdmin()))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("Usuario editado"),
                        containsString("nombre: Ana → Ana B"), containsString("Concierto eliminado"),
                        containsString("Jefa"))));

        mvc.perform(get("/admin/logs").param("accion", "CONCIERTO_ELIMINADO").with(comoAdmin()))
                .andExpect(content().string(allOf(containsString("Coldplay · "),
                        not(containsString("nombre: Ana → Ana B")))));
    }

    @Test
    void seExportaACsvConLosFiltros() throws Exception {
        mvc.perform(post("/admin/usuarios/" + ana.getUsuarioId()).with(comoAdmin()).with(csrf())
                .param("nombreUsuario", "Ana; \"la jefa\"").param("email", "ana@x.com").param("rol", "Registrado"));
        mvc.perform(post("/admin/conciertos/" + madrid + "/eliminar").with(comoAdmin()).with(csrf()));

        byte[] csv = mvc.perform(get("/admin/logs/csv").param("accion", "USUARIO_EDITADO").with(comoAdmin()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", containsString("attachment; filename=\"logs-admin-")))
                .andReturn().getResponse().getContentAsByteArray();

        String[] lineas = new String(csv, StandardCharsets.UTF_8).split("\r\n");
        assertThat(lineas).hasSize(2);
        assertThat(lineas[0]).isEqualTo("\uFEFFFecha;Administrador;ID administrador;Acción;ID afectado;Detalle");
        // el detalle lleva ; y comillas: va entre comillas y con las comillas duplicadas
        assertThat(lineas[1]).contains(";Jefa;" + admin.getUsuarioId() + ";Usuario editado;" + ana.getUsuarioId() + ";")
                .endsWith("\"Ana; \"\"la jefa\"\" (ana@x.com): nombre: Ana → Ana; \"\"la jefa\"\"\"");
    }

    @Test
    void elCsvNoDejaEjecutarFormulas() {
        assertThat(LogAdminExportador.campo("=HYPERLINK(\"x\")")).isEqualTo("\"'=HYPERLINK(\"\"x\"\")\"");
        assertThat(LogAdminExportador.campo("-1+1")).isEqualTo("'-1+1");
        assertThat(LogAdminExportador.campo("Ana")).isEqualTo("Ana");
    }

    @Test
    void seExportaAPdf() throws Exception {
        mvc.perform(post("/admin/conciertos/" + madrid + "/eliminar").with(comoAdmin()).with(csrf()));

        byte[] pdf = mvc.perform(get("/admin/logs/pdf").param("busqueda", "coldplay").with(comoAdmin()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", containsString(".pdf\"")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        // tambien sin ningun registro
        mvc.perform(get("/admin/logs/pdf").param("accion", "ENTRADA_CREADA").with(comoAdmin()))
                .andExpect(status().isOk());
    }

    @Test
    void soloLosAdministradoresVenElRegistro() throws Exception {
        for (String ruta : List.of("/admin/logs", "/admin/logs/csv", "/admin/logs/pdf")) {
            mvc.perform(get(ruta).with(comoAna())).andExpect(status().isForbidden());
        }
    }

    private LogAdmin unico(AccionAdmin accion) {
        List<LogAdmin> deEsaAccion = logs.findAll().stream().filter(l -> l.getAccion() == accion).toList();
        assertThat(deEsaAccion).hasSize(1);
        return deEsaAccion.get(0);
    }

    private UserRequestPostProcessor comoAdmin() {
        return user(admin.getUsuarioId().toString()).roles("Administrador");
    }

    private UserRequestPostProcessor comoAna() {
        return user(ana.getUsuarioId().toString()).roles("Registrado");
    }
}
