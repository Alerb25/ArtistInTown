package com.artsistintown.demo.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// formulario de /registro (mutable para Thymeleaf; ver ConciertoForm)
@Getter
@Setter
@NoArgsConstructor
public class RegistroForm {

    @NotBlank
    @Size(max = 50)
    private String nombreUsuario;

    @NotBlank
    @Email
    @Size(max = 100)
    private String email;

    // BCrypt solo tiene en cuenta los primeros 72 bytes
    @NotBlank
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String password;

    private String confirmacion;

    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isConfirmacionValida() {
        return password == null || password.equals(confirmacion);
    }
}
