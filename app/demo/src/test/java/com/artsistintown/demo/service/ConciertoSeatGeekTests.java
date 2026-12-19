package com.artsistintown.demo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.service.SeatGeekCliente.EventoSeatGeek;

@SpringBootTest
@Transactional
class ConciertoSeatGeekTests {

    @Autowired
    ConciertoService service;
    @Autowired
    ConciertoRepository conciertos;

    private static EventoSeatGeek evento(String recinto, boolean cancelado) {
        return new EventoSeatGeek("SG1", LocalDate.now().plusMonths(2), "Madrid", recinto,
                "https://seatgeek.com/coldplay-tickets/SG1", List.of("Coldplay"), cancelado);
    }

    @Test
    void unEventoSeCreaUnaVezYDespuesSeActualizaSinTocarElPrecio() {
        assertThat(service.guardarDeSeatGeek(evento("Estadio", false), "111239", "Coldplay")).isTrue();
        Concierto c = conciertos.findBySeatgeekId("SG1").orElseThrow();
        assertThat(c.getPrecio()).isZero();
        // un administrador le pone precio: la siguiente importacion lo conserva
        c.setPrecio(50);
        conciertos.save(c);

        assertThat(service.guardarDeSeatGeek(evento("Otro estadio", false), "111239", "Coldplay")).isFalse();

        c = conciertos.findBySeatgeekId("SG1").orElseThrow();
        assertThat(conciertos.count()).isEqualTo(1);
        assertThat(c.getRecinto()).isEqualTo("Otro estadio");
        assertThat(c.getPrecio()).isEqualTo(50.0);
        assertThat(service.obtener(c.getConciertoId()).url()).isEqualTo("https://seatgeek.com/coldplay-tickets/SG1");
    }

    @Test
    void unEventoCanceladoNoSeCreaYSiExistiaSeElimina() {
        assertThat(service.guardarDeSeatGeek(evento("Estadio", true), "111239", "Coldplay")).isFalse();
        assertThat(conciertos.count()).isZero();

        service.guardarDeSeatGeek(evento("Estadio", false), "111239", "Coldplay");
        service.guardarDeSeatGeek(evento("Estadio", true), "111239", "Coldplay");
        assertThat(conciertos.findBySeatgeekId("SG1")).isEmpty();
    }
}
