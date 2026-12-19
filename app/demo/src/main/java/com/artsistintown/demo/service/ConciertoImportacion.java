package com.artsistintown.demo.service;

import java.text.Normalizer;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.artsistintown.demo.dto.ArtistaResponse;

import lombok.extern.slf4j.Slf4j;

/**
 * Importa los conciertos de SeatGeek. En cada ronda busca los proximos eventos de cada
 * artista del catalogo y guarda como concierto los que tienen a ese artista entre sus
 * participantes (la busqueda de SeatGeek tambien devuelve tributos y nombres parecidos).
 * Los eventos ya importados se actualizan, no se duplican. Se configura con las propiedades
 * seatgeek.* de application.properties; sin client_id no hace nada.
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "seatgeek.importacion.activa", havingValue = "true", matchIfMissing = true)
public class ConciertoImportacion {

    private final ConciertoService conciertoService;
    private final ArtistaService artistaService;
    private final SeatGeekCliente api;
    private final int maxArtistas;
    private final Duration pausa;

    public ConciertoImportacion(ConciertoService conciertoService, ArtistaService artistaService,
            SeatGeekCliente api,
            @Value("${seatgeek.importacion.max-artistas:500}") int maxArtistas,
            @Value("${seatgeek.importacion.pausa:PT1S}") Duration pausa) {
        this.conciertoService = conciertoService;
        this.artistaService = artistaService;
        this.api = api;
        this.maxArtistas = maxArtistas;
        this.pausa = pausa;
    }

    @Scheduled(initialDelayString = "${seatgeek.importacion.retraso-inicial:PT1M}",
            fixedDelayString = "${seatgeek.importacion.intervalo:PT12H}")
    public void importar() {
        if (!api.configurado()) {
            log.info("Sin client_id de SeatGeek (SEATGEEK_CLIENT_ID): no se importan conciertos");
            return;
        }
        List<ArtistaResponse> artistas = artistaService.catalogo(maxArtistas);
        int nuevos = 0;
        int actualizados = 0;
        for (ArtistaResponse artista : artistas) {
            if (!esperar()) {
                break;
            }
            try {
                for (SeatGeekCliente.EventoSeatGeek evento : api.conciertosDe(artista.nombreArtista())) {
                    if (!participa(artista.nombreArtista(), evento.artistas())) {
                        continue;
                    }
                    try {
                        if (conciertoService.guardarDeSeatGeek(evento, artista.artistaId(),
                                artista.nombreArtista())) {
                            nuevos++;
                        } else {
                            actualizados++;
                        }
                    } catch (RuntimeException e) {
                        log.warn("No se pudo guardar el evento {} de SeatGeek: {}", evento.id(), e.getMessage());
                    }
                }
            } catch (RuntimeException e) {
                log.warn("No se pudieron leer los conciertos de {} en SeatGeek: {}",
                        artista.nombreArtista(), e.getMessage());
            }
        }
        log.info("Conciertos de SeatGeek: {} nuevos y {} actualizados de {} artistas",
                nuevos, actualizados, artistas.size());
    }

    // el artista esta entre los participantes (sin distinguir mayusculas ni tildes)
    static boolean participa(String artista, List<String> participantes) {
        String buscado = normalizar(artista);
        return participantes.stream().anyMatch(p -> normalizar(p).equals(buscado));
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    // false si se interrumpe (la aplicacion se esta cerrando)
    private boolean esperar() {
        try {
            Thread.sleep(pausa);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
