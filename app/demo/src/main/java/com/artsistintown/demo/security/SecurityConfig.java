package com.artsistintown.demo.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import com.artsistintown.demo.repository.UsuarioRepository;

@Configuration
@EnableMethodSecurity // reglas por rol y propietario: ver Permisos
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, LoginSocialService loginSocial,
            UsuarioRepository usuarios) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // el catalogo se puede consultar sin iniciar sesion
                        .requestMatchers(HttpMethod.GET, "/api/artistas/**", "/api/conciertos/**").permitAll()
                        // paginas publicas del frontend (VistaController) y recursos estaticos
                        .requestMatchers(HttpMethod.GET, "/", "/login",
                                "/conciertos", "/conciertos/*", "/artistas", "/artistas/*",
                                "/registro", "/favicon.ico",
                                "/img/**", "/css/**", "/js/**").permitAll()
                        // paginas de administracion del frontend
                        .requestMatchers("/admin", "/admin/**").hasRole("Administrador")
                        // alta de cuenta con correo y contraseña
                        .requestMatchers(HttpMethod.POST, "/registro").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                // cookie XSRF-TOKEN que el cliente devuelve en la cabecera X-XSRF-TOKEN
                .csrf(csrf -> csrf.spa())
                // la API responde 401 en vez de redirigir a la pagina de login
                .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        PathPatternRequestMatcher.withDefaults().matcher("/api/**")))
                .oauth2Login(oauth2 -> oauth2
                        // pagina de login del frontend en lugar de la generada por Spring
                        .loginPage("/login")
                        .userInfoEndpoint(userInfo -> userInfo
                                .oidcUserService(loginSocial::cargarGoogle)
                                .userService(loginSocial::cargarGithub))
                        // tras iniciar sesion se vuelve al frontend
                        .defaultSuccessUrl("/", true))
                // correo y contraseña: el formulario de /login envia POST /login (ver LoginLocalService)
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", true))
                .logout(logout -> logout.logoutSuccessUrl("/"))
                // rol y existencia del usuario leidos de la BD en cada peticion
                .addFilterBefore(new SesionActualizadaFilter(usuarios), AnonymousAuthenticationFilter.class);
        return http.build();
    }

    // BCrypt con prefijo {bcrypt}: permite cambiar de algoritmo sin invalidar los hashes guardados
    @Bean
    static PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
