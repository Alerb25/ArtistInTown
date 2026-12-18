package com.artsistintown.demo.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.UsuarioRepository;
import com.artsistintown.demo.service.UsuarioService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginLocalTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UsuarioService usuarioService;
    @Autowired
    UsuarioRepository usuarios;
    @Autowired
    LoginLocalService loginLocal;

    @Test
    void elRegistroEsPublicoYCreaUnaCuentaConContrasenaCifrada() throws Exception {
        mvc.perform(get("/registro")).andExpect(status().isOk()).andExpect(view().name("registro"));

        mvc.perform(post("/registro").with(csrf())
                .param("nombreUsuario", "Ana")
                .param("email", "ana@x.com")
                .param("password", "secreta123")
                .param("confirmacion", "secreta123"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("exito"));

        Usuario ana = usuarios.findByEmailIgnoreCase("ana@x.com").orElseThrow();
        assertThat(ana.getRol()).isEqualTo("Registrado");
        assertThat(ana.getPassword()).startsWith("{bcrypt}").doesNotContain("secreta123");
    }

    @Test
    void elRegistroValidaElFormulario() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                .param("nombreUsuario", "Ana")
                .param("email", "no-es-un-correo")
                .param("password", "corta")
                .param("confirmacion", "otra"))
                .andExpect(status().isOk()).andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("form", "email", "password", "confirmacionValida"));
        assertThat(usuarios.count()).isZero();
    }

    @Test
    void noSePuedeRegistrarUnCorreoYaUsado() throws Exception {
        usuarioService.obtenerOCrear("ana@x.com", "Ana");
        mvc.perform(post("/registro").with(csrf())
                .param("nombreUsuario", "Otra")
                .param("email", "ANA@x.com")
                .param("password", "secreta123")
                .param("confirmacion", "secreta123"))
                .andExpect(view().name("registro"))
                .andExpect(content().string(containsString("Ya existe una cuenta con ese correo")));
    }

    @Test
    void seIniciaSesionConCorreoYContrasena() throws Exception {
        Long id = usuarioService.registrar("Ana", "ana@x.com", "secreta123").usuarioId();

        // getName() es el usuarioId, igual que en el login social
        mvc.perform(post("/login").with(csrf()).param("email", "Ana@X.com").param("password", "secreta123"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername(id.toString()).withRoles("Registrado"));

        mvc.perform(post("/login").with(csrf()).param("email", "ana@x.com").param("password", "incorrecta"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void lasCuentasSocialesNoTienenLoginConContrasena() throws Exception {
        usuarioService.obtenerOCrear("ana@x.com", "Ana");
        mvc.perform(post("/login").with(csrf()).param("email", "ana@x.com").param("password", ""))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    // alguien registra el correo de Ana antes que ella; cuando Ana entra con Google
    // (que si verifica el correo), esa contraseña deja de servir
    @Test
    void elLoginSocialAnulaUnaContrasenaPrevia() throws Exception {
        usuarioService.registrar("Ana", "ana@x.com", "secreta123");
        usuarioService.obtenerOCrear("ana@x.com", "Ana");

        assertThat(usuarios.findByEmailIgnoreCase("ana@x.com").orElseThrow().getPassword()).isNull();
        mvc.perform(post("/login").with(csrf()).param("email", "ana@x.com").param("password", "secreta123"))
                .andExpect(unauthenticated());
    }

    @Test
    void unCambioDeRolSeAplicaTambienConLoginLocal() throws Exception {
        usuarioService.registrar("Ana", "ana@x.com", "secreta123");
        Usuario ana = usuarios.findByEmailIgnoreCase("ana@x.com").orElseThrow();
        UsuarioLocal sesion = (UsuarioLocal) loginLocal.loadUserByUsername("ana@x.com");

        // la sesion tiene rol Registrado; en la BD ya es Administrador
        ana.setRol("Administrador");
        usuarios.saveAndFlush(ana);
        mvc.perform(get("/admin").with(user(sesion))).andExpect(view().name("admin"));

        usuarios.delete(ana);
        usuarios.flush();
        mvc.perform(get("/api/auth/me").with(user(sesion))).andExpect(status().isUnauthorized());
    }
}
