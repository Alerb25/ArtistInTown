package com.artsistintown.demo.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.artsistintown.demo.dto.UsuarioRequest;
import com.artsistintown.demo.dto.UsuarioResponse;
import com.artsistintown.demo.service.EntradaService;
import com.artsistintown.demo.service.UsuarioService;

import lombok.RequiredArgsConstructor;

/**
 * Reglas de acceso usadas en los @PreAuthorize de los controladores.
 * Un administrador puede todo; el resto, solo lo que es suyo.
 */
@Component
@RequiredArgsConstructor
public class Permisos {

    private final UsuarioService usuarioService;
    private final EntradaService entradaService;

    public boolean admin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_Administrador".equals(a.getAuthority()));
    }

    public boolean usuario(Authentication auth, Long usuarioId) {
        return admin(auth) || esElMismo(auth, usuarioId);
    }

    // El rol y el email solo los cambia un administrador. El email identifica la cuenta
    // en el login social: poner el de otra persona permitiria apropiarse de su cuenta.
    public boolean actualizarUsuario(Authentication auth, Long usuarioId, UsuarioRequest req) {
        if (admin(auth)) {
            return true;
        }
        if (!esElMismo(auth, usuarioId)) {
            return false;
        }
        UsuarioResponse actual = usuarioService.obtener(usuarioId);
        return actual.rol().equals(req.rol()) && actual.email().equalsIgnoreCase(req.email());
    }

    // si la entrada no existe responde igual que si fuera de otro (403), para no
    // revelar que ids existen; el administrador si recibe el 404
    public boolean entrada(Authentication auth, Long entradaId) {
        if (admin(auth)) {
            return true;
        }
        return entradaService.propietario(entradaId).map(id -> esElMismo(auth, id)).orElse(false);
    }

    // getName() es el usuarioId local (ver LoginSocialService)
    private static boolean esElMismo(Authentication auth, Long usuarioId) {
        return auth.getName().equals(String.valueOf(usuarioId));
    }
}
