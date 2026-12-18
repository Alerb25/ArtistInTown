package com.artsistintown.demo.security;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.UsuarioRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * El rol se copia en la sesion al iniciar sesion. Este filtro lo vuelve a leer de la BD en
 * cada peticion: si un administrador cambia el rol de alguien, se aplica en su siguiente
 * peticion; si el usuario se ha eliminado, se cierra su sesion.
 */
class SesionActualizadaFilter extends OncePerRequestFilter {

    private final UsuarioRepository usuarios;
    private final SecurityContextRepository contextos = new HttpSessionSecurityContextRepository();

    SesionActualizadaFilter(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof OAuth2AuthenticationToken
                || (auth instanceof UsernamePasswordAuthenticationToken && auth.getPrincipal() instanceof UsuarioLocal)) {
            Optional<Usuario> usuario = buscar(auth.getName());
            if (usuario.isEmpty()) {
                SecurityContextHolder.clearContext();
                HttpSession sesion = request.getSession(false);
                if (sesion != null) {
                    sesion.invalidate();
                }
            } else {
                List<GrantedAuthority> actuales = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.get().getRol()));
                if (!List.copyOf(auth.getAuthorities()).equals(actuales)) {
                    SecurityContext contexto = SecurityContextHolder.createEmptyContext();
                    contexto.setAuthentication(conAutoridades(auth, actuales));
                    SecurityContextHolder.setContext(contexto);
                    contextos.saveContext(contexto, request, response);
                }
            }
        }
        chain.doFilter(request, response);
    }

    private static Authentication conAutoridades(Authentication auth, List<GrantedAuthority> autoridades) {
        if (auth instanceof OAuth2AuthenticationToken token) {
            return new OAuth2AuthenticationToken(token.getPrincipal(), autoridades,
                    token.getAuthorizedClientRegistrationId());
        }
        return UsernamePasswordAuthenticationToken.authenticated(auth.getPrincipal(), null, autoridades);
    }

    // getName() es el usuarioId local (ver LoginSocialService y UsuarioLocal)
    private Optional<Usuario> buscar(String nombre) {
        try {
            return usuarios.findById(Long.valueOf(nombre));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
