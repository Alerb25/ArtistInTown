package com.artsistintown.demo.security;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.service.UsuarioService;

import lombok.RequiredArgsConstructor;

/**
 * Asocia la cuenta de Google o GitHub con un Usuario local a partir de su email.
 * Solo se aceptan emails verificados por el proveedor: si no, cualquiera podria
 * entrar en la cuenta de otra persona declarando su email.
 *
 * En ambos casos, getName() del usuario autenticado es el usuarioId local.
 */
@Service
@RequiredArgsConstructor
public class LoginSocialService {

    private static final String USUARIO_ID = "usuarioId";

    private final UsuarioService usuarioService;

    private final OidcUserService oidcUserService = new OidcUserService();
    private final DefaultOAuth2UserService oauth2UserService = new DefaultOAuth2UserService();
    private final RestClient restClient = RestClient.create();

    private record EmailGithub(String email, boolean primary, boolean verified) {
    }

    public OidcUser cargarGoogle(OidcUserRequest request) {
        OidcUser google = oidcUserService.loadUser(request);
        if (google.getEmail() == null || !Boolean.TRUE.equals(google.getEmailVerified())) {
            throw emailNoVerificado();
        }

        Usuario usuario = usuarioService.obtenerOCrear(google.getEmail(), google.getFullName());

        Map<String, Object> claims = new HashMap<>(google.getClaims());
        claims.put(USUARIO_ID, usuario.getUsuarioId());
        return new DefaultOidcUser(autoridades(usuario), google.getIdToken(), new OidcUserInfo(claims), USUARIO_ID);
    }

    public OAuth2User cargarGithub(OAuth2UserRequest request) {
        OAuth2User github = oauth2UserService.loadUser(request);
        String email = emailPrincipalGithub(request);

        // el nombre es opcional en GitHub; login siempre existe
        String nombre = github.getAttribute("name");
        if (nombre == null || nombre.isBlank()) {
            nombre = github.getAttribute("login");
        }
        Usuario usuario = usuarioService.obtenerOCrear(email, nombre);

        Map<String, Object> atributos = new HashMap<>(github.getAttributes());
        atributos.put(USUARIO_ID, usuario.getUsuarioId());
        return new DefaultOAuth2User(autoridades(usuario), atributos, USUARIO_ID);
    }

    // /user solo incluye el email si es publico, y no indica si esta verificado
    private String emailPrincipalGithub(OAuth2UserRequest request) {
        String url = request.getClientRegistration().getProviderDetails().getUserInfoEndpoint().getUri() + "/emails";
        List<EmailGithub> emails;
        try {
            emails = restClient.get()
                    .uri(url)
                    .headers(h -> h.setBearerAuth(request.getAccessToken().getTokenValue()))
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<EmailGithub>>() {
                    });
        } catch (RestClientException e) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("email_no_disponible", "No se pudo consultar el email en GitHub", null), e);
        }
        if (emails == null) {
            throw emailNoVerificado();
        }
        return emails.stream()
                .filter(e -> e.primary() && e.verified())
                .map(EmailGithub::email)
                .findFirst()
                .orElseThrow(LoginSocialService::emailNoVerificado);
    }

    private static List<GrantedAuthority> autoridades(Usuario usuario) {
        return List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol()));
    }

    private static OAuth2AuthenticationException emailNoVerificado() {
        return new OAuth2AuthenticationException(
                new OAuth2Error("email_no_verificado", "La cuenta no tiene un email verificado", null));
    }
}
