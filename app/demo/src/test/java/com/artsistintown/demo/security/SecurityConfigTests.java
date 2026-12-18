package com.artsistintown.demo.security;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.service.ArtistaService;
import com.artsistintown.demo.service.UsuarioService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityConfigTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UsuarioService usuarioService;
    @Autowired
    ConciertoRepository conciertos;
    // los tests no llaman a TheAudioDB
    @MockitoBean
    ArtistaService artistaService;

    @Test
    void loginOfreceContrasenaYAmbosProveedores() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(allOf(
                        containsString("name=\"password\""),
                        containsString("href=\"/registro\""),
                        containsString("/oauth2/authorization/google"),
                        containsString("/oauth2/authorization/github"))));
    }

    @Test
    void elLoginFallidoMuestraUnError() throws Exception {
        mvc.perform(get("/login").param("error", "")).andExpect(status().isOk())
                .andExpect(content().string(containsString("No se ha podido iniciar sesión")));
        mvc.perform(get("/login")).andExpect(content().string(not(containsString("No se ha podido iniciar sesión"))));
    }

    @Test
    void elFrontendPublicoNoExigeLogin() throws Exception {
        Concierto c = new Concierto();
        c.setArtistaId("111");
        c.setNombreArtista("Coldplay");
        c.setFecha(LocalDate.now().plusDays(30));
        c.setCiudad("Madrid");
        c.setRecinto("Sala");
        c.setPrecio(10);
        Long id = conciertos.save(c).getConciertoId();
        when(artistaService.buscarPorId("111"))
                .thenReturn(new ArtistaResponse("111", "Coldplay", "Rock", null, null, null, 0));

        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("index"))
                // los enlaces apuntan a las rutas del controlador, no a ficheros .html
                .andExpect(content().string(allOf(
                        containsString("href=\"/conciertos\""),
                        containsString("href=\"/conciertos/" + id + "\""),
                        not(containsString(".html\"")))));
        mvc.perform(get("/conciertos")).andExpect(view().name("conciertos"));
        mvc.perform(get("/conciertos/" + id)).andExpect(view().name("concierto-detalle"));
        mvc.perform(get("/artistas")).andExpect(view().name("artistas"));
        mvc.perform(get("/artistas/111")).andExpect(view().name("artista-detalle"));
    }

    @Test
    void lasPaginasDeAdminExigenSerAdministrador() throws Exception {
        mvc.perform(get("/admin").accept("text/html")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
        mvc.perform(get("/admin").with(user("1").roles("Usuario"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(user("1").roles("Administrador"))).andExpect(view().name("admin"));
        mvc.perform(get("/admin/usuarios").with(user("1").roles("Administrador"))).andExpect(view().name("admin-usuarios"));
    }

    @Test
    void elPanelMuestraLosTotales() throws Exception {
        usuarioService.obtenerOCrear("ana@x.com", "Ana");
        mvc.perform(get("/admin/dashboard").with(user("1").roles("Administrador"))).andExpect(status().isOk())
                .andExpect(model().attribute("totalUsuarios", 1L))
                .andExpect(model().attributeExists("totalArtistas", "totalConciertos", "totalAsistencias"));
        mvc.perform(get("/admin/estadisticas").with(user("1").roles("Administrador"))).andExpect(status().isOk());
    }

    @Test
    void losFormulariosPostLlevanTokenCsrf() throws Exception {
        mvc.perform(get("/admin").with(user("1").roles("Administrador")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void redirigeACadaProveedor() throws Exception {
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://accounts.google.com/")));
        mvc.perform(get("/oauth2/authorization/github")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", allOf(
                        startsWith("https://github.com/login/oauth/authorize"),
                        containsString("user:email"))));
    }

    @Test
    void elCatalogoEsPublicoYElRestoExigeLogin() throws Exception {
        mvc.perform(get("/api/conciertos")).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/conciertos/1").with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    void lasEscriturasExigenTokenCsrf() throws Exception {
        mvc.perform(delete("/api/conciertos/1").with(user("1").roles("Administrador"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/conciertos/1").with(user("1").roles("Administrador")).with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void meDevuelveElUsuarioDeLaSesion() throws Exception {
        Long id = usuarioService.obtenerOCrear("ana@x.com", "Ana").getUsuarioId();
        mvc.perform(get("/api/auth/me").with(user(id.toString()))).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@x.com"));
    }
}
