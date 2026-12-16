package com.artsistintown.demo.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.UsuarioRepository;
import com.sun.net.httpserver.HttpServer;

@SpringBootTest
@Transactional
class LoginSocialServiceTests {

    private static final OAuth2AccessToken TOKEN = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,
            "token", Instant.now(), Instant.now().plusSeconds(60));

    @Autowired
    LoginSocialService loginSocial;
    @Autowired
    UsuarioRepository usuarios;

    HttpServer github;

    @BeforeEach
    void arrancarGithubFalso() throws Exception {
        github = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        github.start();
    }

    @AfterEach
    void pararGithubFalso() {
        github.stop(0);
    }

    @Test
    void githubRegistraAlUsuarioConSuEmailPrincipalVerificado() {
        responder("/user", 200, "{\"id\":1,\"login\":\"ana\",\"name\":null,\"email\":null}");
        responder("/user/emails", 200, """
                [{"email":"otro@x.com","primary":false,"verified":true,"visibility":null},
                 {"email":"ana@x.com","primary":true,"verified":true,"visibility":"private"}]""");

        var principal = loginSocial.cargarGithub(peticionGithub());

        Usuario u = usuarios.findByEmail("ana@x.com").orElseThrow();
        assertThat(u.getNombreUsuario()).isEqualTo("ana");
        assertThat(u.getRol()).isEqualTo("Registrado");
        assertThat(principal.getName()).isEqualTo(u.getUsuarioId().toString());
        assertThat(principal.getAuthorities()).extracting("authority").containsExactly("ROLE_Registrado");
    }

    @Test
    void githubRechazaEmailSinVerificar() {
        responder("/user", 200, "{\"id\":1,\"login\":\"ana\"}");
        responder("/user/emails", 200, "[{\"email\":\"ana@x.com\",\"primary\":true,\"verified\":false}]");

        assertThatThrownBy(() -> loginSocial.cargarGithub(peticionGithub()))
                .isInstanceOf(OAuth2AuthenticationException.class);
        assertThat(usuarios.count()).isZero();
    }

    @Test
    void githubFallaElLoginSiNoSePuedenLeerLosEmails() {
        responder("/user", 200, "{\"id\":1,\"login\":\"ana\"}");
        responder("/user/emails", 403, "{}");

        assertThatThrownBy(() -> loginSocial.cargarGithub(peticionGithub()))
                .isInstanceOf(OAuth2AuthenticationException.class);
    }

    @Test
    void googleReutilizaElUsuarioExistenteYConservaSuRol() {
        Usuario existente = new Usuario();
        existente.setNombreUsuario("Ana");
        existente.setEmail("ana@x.com");
        existente.setRol("Administrador");
        usuarios.saveAndFlush(existente);

        var principal = loginSocial.cargarGoogle(peticionGoogle("Ana@x.com", true));

        assertThat(usuarios.count()).isEqualTo(1);
        assertThat(principal.getName()).isEqualTo(existente.getUsuarioId().toString());
        assertThat(principal.getAuthorities()).extracting("authority").containsExactly("ROLE_Administrador");
    }

    @Test
    void googleRechazaEmailSinVerificar() {
        assertThatThrownBy(() -> loginSocial.cargarGoogle(peticionGoogle("ana@x.com", false)))
                .isInstanceOf(OAuth2AuthenticationException.class);
        assertThat(usuarios.count()).isZero();
    }

    private void responder(String ruta, int estado, String json) {
        github.createContext(ruta, exchange -> {
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            boolean autorizado = "Bearer token".equals(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(autorizado ? estado : 401, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    private OAuth2UserRequest peticionGithub() {
        ClientRegistration registro = CommonOAuth2Provider.GITHUB.getBuilder("github")
                .clientId("id").clientSecret("secret")
                .userInfoUri("http://localhost:" + github.getAddress().getPort() + "/user")
                .build();
        return new OAuth2UserRequest(registro, TOKEN);
    }

    private OidcUserRequest peticionGoogle(String email, boolean verificado) {
        // sin userInfoUri los datos salen solo del id token
        ClientRegistration registro = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId("id").clientSecret("secret").userInfoUri(null).build();
        var idToken = new OidcIdToken("id-token", Instant.now(), Instant.now().plusSeconds(60),
                Map.of("sub", "123", "name", "Ana", "email", email, "email_verified", verificado));
        return new OidcUserRequest(registro, TOKEN, idToken);
    }
}
