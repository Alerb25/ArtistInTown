package com.artsistintown.demo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

class SeatGeekClienteTests {

    private final JsonMapper json = JsonMapper.builder().build();
    private final SeatGeekCliente cliente = new SeatGeekCliente(json, "", "");

    @Test
    void sinClientIdNoEstaConfiguradoYNoLlamaALaApi() {
        assertThat(cliente.configurado()).isFalse();
        assertThat(cliente.conciertosDe("Coldplay")).isEmpty();
    }

    @Test
    void mapeaUnEventoConRecintoYParticipantes() {
        var e = cliente.mapear(json.readTree("""
                {"id":5678901,"url":"https://seatgeek.com/coldplay-tickets/5678901",
                 "datetime_local":"2027-06-12T20:00:00","date_tbd":false,"status":"normal",
                 "venue":{"name":"Estadio Metropolitano","city":"Madrid","country":"ES"},
                 "performers":[{"name":"Coldplay"},{"name":"Telonero"}]}"""));

        assertThat(e.id()).isEqualTo("5678901");
        assertThat(e.fecha()).isEqualTo(LocalDate.of(2027, 6, 12));
        assertThat(e.recinto()).isEqualTo("Estadio Metropolitano");
        assertThat(e.ciudad()).isEqualTo("Madrid");
        assertThat(e.artistas()).containsExactly("Coldplay", "Telonero");
        assertThat(e.cancelado()).isFalse();
    }

    @Test
    void seDetectaLaCancelacion() {
        var e = cliente.mapear(json.readTree("""
                {"id":1,"datetime_local":"2027-01-01T21:00:00","status":"cancelled",
                 "venue":{"name":"Arena","city":"London"}}"""));

        assertThat(e.artistas()).isEmpty();
        assertThat(e.cancelado()).isTrue();
    }

    @Test
    void unEventoSinFechaDecididaOSinRecintoSeDescarta() {
        assertThat(cliente.mapear(json.readTree("""
                {"id":1,"datetime_local":"2027-01-01T03:30:00","date_tbd":true,
                 "venue":{"name":"Arena","city":"Madrid"}}"""))).isNull();
        assertThat(cliente.mapear(json.readTree("""
                {"id":1,"datetime_local":"2027-01-01T21:00:00"}"""))).isNull();
    }

    @Test
    void elArtistaDebeEstarEntreLosParticipantesSinDistinguirMayusculasNiTildes() {
        assertThat(ConciertoImportacion.participa("ROSALÍA", List.of("Rosalia"))).isTrue();
        assertThat(ConciertoImportacion.participa("Queen", List.of("Queen Tribute Band"))).isFalse();
        assertThat(ConciertoImportacion.participa("Queen", List.of())).isFalse();
    }
}
