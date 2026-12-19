package com.artsistintown.demo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.model.Artista;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.repository.ArtistaRepository;
import com.artsistintown.demo.repository.ConciertoRepository;

@SpringBootTest
@Transactional
class ArtistaServiceTests {

    @Autowired
    ArtistaService service;
    @Autowired
    ArtistaRepository artistas;
    @Autowired
    ConciertoRepository conciertos;
    // los tests no llaman a TheAudioDB
    @MockitoBean
    TheAudioDbCliente api;

    @Test
    void unArtistaYaCargadoSeLeeDelCatalogoSinLlamarALaApi() {
        Artista a = new Artista("111", "Coldplay");
        a.setFoto("foto.jpg");
        a.setActualizadoEn(LocalDateTime.now());
        artistas.save(a);

        assertThat(service.buscarPorId("111").foto()).isEqualTo("foto.jpg");
        verify(api, never()).buscarPorId(anyString());
    }

    @Test
    void unArtistaSinCargarSeLeeDeLaApiYSeGuarda() {
        artistas.save(new Artista("222", "Rosalía"));
        when(api.buscarPorId("222")).thenReturn(Optional.of(respuesta("222", "ROSALÍA")));

        assertThat(service.buscarPorId("222").nombreArtista()).isEqualTo("ROSALÍA");
        Artista guardado = artistas.findById("222").orElseThrow();
        assertThat(guardado.getActualizadoEn()).isNotNull();
        assertThat(guardado.getGenero()).isEqualTo("Pop");
    }

    @Test
    void siLaApiFallaSeUsaLoQueHayEnElCatalogo() {
        artistas.save(new Artista("333", "Quevedo"));
        when(api.buscarPorId("333")).thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));

        assertThat(service.buscarPorId("333").nombreArtista()).isEqualTo("Quevedo");
    }

    @Test
    void laBusquedaExactaGuardaLosResultadosEnElCatalogo() {
        when(api.buscarPorNombre("coldplay")).thenReturn(List.of(respuesta("111", "Coldplay")));

        service.buscarPorNombre("coldplay");

        assertThat(artistas.existsById("111")).isTrue();
    }

    @Test
    void elCatalogoSeBuscaPorParteDelNombreYPrimeroLosQueEmpiezanPorElTexto() {
        artistas.save(new Artista("1", "Mi Rosa"));
        artistas.save(new Artista("2", "Rosalía"));
        artistas.save(new Artista("3", "Coldplay"));

        assertThat(service.buscarEnCatalogo("ROS", 10)).extracting(ArtistaResponse::nombreArtista)
                .containsExactly("Rosalía", "Mi Rosa");
        assertThat(service.buscarEnCatalogo(" ", 10)).isEmpty();
    }

    @Test
    void seIncorporanLosArtistasDeLosConciertosYSeActualizanLosPendientes() {
        Concierto c = new Concierto();
        c.setArtistaId("444");
        c.setNombreArtista("Aitana");
        c.setFecha(java.time.LocalDate.now().plusDays(3));
        c.setCiudad("Madrid");
        c.setRecinto("WiZink");
        c.setPrecio(30);
        conciertos.save(c);

        assertThat(service.incorporarDeConciertos()).isEqualTo(1);
        assertThat(service.incorporarDeConciertos()).isZero();
        assertThat(service.pendientesDeActualizar(LocalDateTime.now(), 10)).containsExactly("444");

        // si TheAudioDB ya no lo tiene se marca para no reintentarlo en cada ronda
        when(api.buscarPorId("444")).thenReturn(Optional.empty());
        service.actualizar("444");
        assertThat(service.pendientesDeActualizar(LocalDateTime.now().minusMinutes(1), 10)).isEmpty();
    }

    private static ArtistaResponse respuesta(String id, String nombre) {
        return new ArtistaResponse(id, nombre, "Pop", "foto.jpg", "Bio", "España", 0);
    }
}
