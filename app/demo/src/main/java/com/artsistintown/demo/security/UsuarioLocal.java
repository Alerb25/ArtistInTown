package com.artsistintown.demo.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.artsistintown.demo.model.Usuario;

/**
 * Usuario que inicia sesion con correo y contraseña. Como en el login social,
 * getUsername() (y por tanto getName() de la autenticacion) es el usuarioId local,
 * no el email: asi Permisos y las vistas funcionan igual con los tres metodos.
 */
public class UsuarioLocal implements UserDetails, CredentialsContainer {

    private final String usuarioId;
    private String password;
    private final List<GrantedAuthority> autoridades;

    public UsuarioLocal(Usuario usuario) {
        this.usuarioId = String.valueOf(usuario.getUsuarioId());
        this.password = usuario.getPassword();
        this.autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol()));
    }

    @Override
    public String getUsername() {
        return usuarioId;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return autoridades;
    }

    // el hash no se guarda en la sesion una vez comprobada la contraseña
    @Override
    public void eraseCredentials() {
        password = null;
    }
}
