package com.artsistintown.demo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// formulario de edicion de usuario del panel (mutable para Thymeleaf; ver ConciertoForm)
@Getter
@Setter
@NoArgsConstructor
public class UsuarioForm {

    @NotBlank
    @Size(max = 50)
    private String nombreUsuario;

    @NotBlank
    @Email
    @Size(max = 100)
    private String email;

    @NotBlank
    @Size(max = 20)
    private String rol;

    public static UsuarioForm from(UsuarioResponse u) {
        UsuarioForm f = new UsuarioForm();
        f.setNombreUsuario(u.nombreUsuario());
        f.setEmail(u.email());
        f.setRol(u.rol());
        return f;
    }

    public UsuarioRequest toRequest() {
        return new UsuarioRequest(nombreUsuario, email, rol);
    }
}
