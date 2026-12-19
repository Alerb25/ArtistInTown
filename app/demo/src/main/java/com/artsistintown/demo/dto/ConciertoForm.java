package com.artsistintown.demo.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Formulario de concierto del panel de administracion. Es mutable (a diferencia de
 * ConciertoRequest) para poder volver a mostrarlo con los datos y errores introducidos.
 */
@Getter
@Setter
@NoArgsConstructor
public class ConciertoForm {

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotBlank
    @Size(max = 50)
    private String ciudad;

    @NotBlank
    @Size(max = 100)
    private String recinto;

    @NotNull
    @PositiveOrZero
    @DecimalMax("999999.99")
    private Double precio;

    @NotBlank
    @Size(max = 50)
    private String artistaId;

    public static ConciertoForm from(ConciertoResponse c) {
        ConciertoForm f = new ConciertoForm();
        f.setFecha(c.fecha());
        f.setCiudad(c.ciudad());
        f.setRecinto(c.recinto());
        f.setPrecio(c.precio());
        f.setArtistaId(c.artistaId());
        return f;
    }

    public ConciertoRequest toRequest() {
        return new ConciertoRequest(fecha, ciudad, recinto, precio, artistaId);
    }
}
