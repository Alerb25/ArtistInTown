package com.artsistintown.demo.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
@EnableMethodSecurity // reglas por rol y propietario: ver Permisos
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, LoginSocialService loginSocial) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // el catalogo se puede consultar sin iniciar sesion
                        .requestMatchers(HttpMethod.GET, "/api/artistas/**", "/api/conciertos/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                // cookie XSRF-TOKEN que el cliente devuelve en la cabecera X-XSRF-TOKEN
                .csrf(csrf -> csrf.spa())
                // la API responde 401 en vez de redirigir a la pagina de login
                .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        PathPatternRequestMatcher.withDefaults().matcher("/api/**")))
                .oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo
                                .oidcUserService(loginSocial::cargarGoogle)
                                .userService(loginSocial::cargarGithub))
                        .defaultSuccessUrl("/api/auth/me", true));
        return http.build();
    }
}
