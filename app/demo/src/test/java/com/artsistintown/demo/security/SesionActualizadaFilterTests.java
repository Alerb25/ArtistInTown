package com.artsistintown.demo.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OAuth2LoginRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.UsuarioRepository;
import com.artsistintown.demo.service.UsuarioService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SesionActualizadaFilterTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UsuarioService usuarioService;
    @Autowired
    UsuarioRepository usuarios;

    @Test
    void unCambioDeRolSeAplicaSinVolverAIniciarSesion() throws Exception {
        Usuario ana = usuarioService.obtenerOCrear("ana@x.com", "Ana");

        // la sesion se creo cuando era administradora; ahora en la BD es Registrado
        mvc.perform(get("/admin").with(sesion(ana.getUsuarioId(), "Administrador")))
                .andExpect(status().isForbidden());

        ana.setRol("Administrador");
        usuarios.saveAndFlush(ana);
        mvc.perform(get("/admin").with(sesion(ana.getUsuarioId(), "Registrado")))
                .andExpect(view().name("admin"));
    }

    @Test
    void laSesionDeUnUsuarioEliminadoDejaDeValer() throws Exception {
        mvc.perform(get("/api/auth/me").with(sesion(999_999L, "Registrado")))
                .andExpect(status().isUnauthorized());
    }

    private static OAuth2LoginRequestPostProcessor sesion(Long usuarioId, String rol) {
        List<GrantedAuthority> autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + rol));
        return oauth2Login().authorities(autoridades)
                .oauth2User(new DefaultOAuth2User(autoridades, Map.of("usuarioId", usuarioId), "usuarioId"));
    }
}
