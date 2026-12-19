package com.artsistintown.demo.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Catalogo local de artistas: copia de los datos de TheAudioDB. Sirve para buscar por
 * parte del nombre (TheAudioDB solo encuentra nombres exactos) y para no consultar la API
 * en cada pagina. ArtistaRefresco la mantiene al dia.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Artista {

    // id de TheAudioDB
    @Id
    @Column(length = 50)
    private String artistaId;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 100)
    private String genero;

    @Column(length = 100)
    private String pais;

    @Column(length = 500)
    private String foto;

    @Column(columnDefinition = "TEXT")
    private String biografia;

    private int vecesEnListas;

    // ultima vez que se leyo de TheAudioDB; null si solo se conoce el id y el nombre
    private LocalDateTime actualizadoEn;

    public Artista(String artistaId, String nombre) {
        this.artistaId = artistaId;
        this.nombre = nombre;
    }
}
