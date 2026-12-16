package com.artsistintown.demo.security;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.service.UsuarioService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityConfigTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UsuarioService usuarioService;

    @Test
    void loginOfreceAmbosProveedores() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("/oauth2/authorization/google"),
                        containsString("/oauth2/authorization/github"))));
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
