package com.artsistintown.demo.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.artsistintown.demo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/**
 * Login con correo y contraseña (formulario de /login). Las cuentas creadas con
 * Google o GitHub no tienen contraseña: con ellas este login no es posible.
 */
@Service
@RequiredArgsConstructor
public class LoginLocalService implements UserDetailsService {

    private final UsuarioRepository usuarios;

    @Override
    public UserDetails loadUserByUsername(String email) {
        return usuarios.findByEmailIgnoreCase(email.trim())
                .filter(u -> u.getPassword() != null)
                .map(UsuarioLocal::new)
                // Spring responde igual que con una contraseña incorrecta: no revela que emails existen
                .orElseThrow(() -> new UsernameNotFoundException("Sin cuenta con contraseña"));
    }
}
