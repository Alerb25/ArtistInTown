package com.artsistintown.demo.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.artsistintown.demo.dto.ArtistaResponse;

import tools.jackson.databind.json.JsonMapper;

class TheAudioDbClienteTests {

    private final JsonMapper json = JsonMapper.builder().build();
    private final TheAudioDbCliente service = new TheAudioDbCliente(json);

    @Test
    void losCamposNulosLleganANullYNoComoTextoNull() {
        ArtistaResponse a = service.mapear(json.readTree("""
                {"idArtist":"1","strArtist":"X","strGenre":null,"strArtistThumb":"",
                 "strBiographyES":null,"strBiographyEN":null,"strCountry":null,"intCharted":null}"""));

        assertThat(a.generoMusica()).isNull();
        assertThat(a.foto()).isNull();
        assertThat(a.biografia()).isNull();
        assertThat(a.pais()).isNull();
        assertThat(a.vecesEnListas()).isZero();
    }

    @Test
    void losNumerosVienenComoTextoYLaBiografiaPrefiereElEspanyol() {
        ArtistaResponse a = service.mapear(json.readTree("""
                {"idArtist":"111239","strArtist":"Coldplay","strGenre":"Alternative Rock",
                 "strBiographyES":"Banda britanica","strBiographyEN":"British band",
                 "strCountry":"London, England","intCharted":"7"}"""));

        assertThat(a.vecesEnListas()).isEqualTo(7);
        assertThat(a.biografia()).isEqualTo("Banda britanica");
        assertThat(a.pais()).isEqualTo("London, England");
    }

    @Test
    void sinBiografiaEnEspanyolUsaLaInglesa() {
        ArtistaResponse a = service.mapear(json.readTree("""
                {"idArtist":"1","strArtist":"X","strBiographyES":null,"strBiographyEN":"English","intCharted":"abc"}"""));

        assertThat(a.biografia()).isEqualTo("English");
        assertThat(a.vecesEnListas()).isZero();
    }
}
