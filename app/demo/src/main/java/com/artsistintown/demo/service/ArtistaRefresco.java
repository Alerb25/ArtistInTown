package com.artsistintown.demo.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Mantiene al dia el catalogo de artistas. En cada ronda:
 * <ol>
 * <li>añade los artistas de los conciertos que aun no estan en el catalogo;</li>
 * <li>añade los artistas de las listas de tendencias de TheAudioDB;</li>
 * <li>vuelve a leer de TheAudioDB los artistas sin cargar o con datos antiguos.</li>
 * </ol>
 * Las llamadas a TheAudioDB van espaciadas para no pasar de su limite de 30 por minuto.
 * Se configura con las propiedades artistas.refresco.* de application.properties.
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "artistas.refresco.activo", havingValue = "true", matchIfMissing = true)
public class ArtistaRefresco {

    // listas de tendencias que se consultan (la clave gratuita devuelve 1 artista por lista)
    private static final List<String> PAISES = List.of("us", "gb");
    private static final List<String> FORMATOS = List.of("singles", "albums");

    private final ArtistaService artistaService;
    private final TheAudioDbCliente api;
    private final Duration antiguedad;
    private final int maxPorRonda;
    private final Duration pausa;

    public ArtistaRefresco(ArtistaService artistaService, TheAudioDbCliente api,
            @Value("${artistas.refresco.antiguedad:P7D}") Duration antiguedad,
            @Value("${artistas.refresco.max-por-ronda:50}") int maxPorRonda,
            @Value("${artistas.refresco.pausa:PT3S}") Duration pausa) {
        this.artistaService = artistaService;
        this.api = api;
        this.antiguedad = antiguedad;
        this.maxPorRonda = maxPorRonda;
        this.pausa = pausa;
    }

    @Scheduled(initialDelayString = "${artistas.refresco.retraso-inicial:PT10S}",
            fixedDelayString = "${artistas.refresco.intervalo:PT6H}")
    public void refrescar() {
        int deConciertos = artistaService.incorporarDeConciertos();
        int deTendencias = incorporarTendencias();

        List<String> pendientes = artistaService.pendientesDeActualizar(
                LocalDateTime.now().minus(antiguedad), maxPorRonda);
        int actualizados = 0;
        for (String id : pendientes) {
            if (!esperar()) {
                break;
            }
            try {
                artistaService.actualizar(id);
                actualizados++;
            } catch (RuntimeException e) {
                log.warn("No se pudo actualizar el artista {}: {}", id, e.getMessage());
            }
        }
        log.info("Catalogo de artistas: {} añadidos de conciertos, {} leidos de tendencias, {} de {} actualizados",
                deConciertos, deTendencias, actualizados, pendientes.size());
    }

    private int incorporarTendencias() {
        int total = 0;
        for (String pais : PAISES) {
            for (String formato : FORMATOS) {
                if (!esperar()) {
                    return total;
                }
                try {
                    for (TheAudioDbCliente.ArtistaTendencia t : api.tendencias(pais, formato)) {
                        artistaService.registrar(t.artistaId(), t.nombre());
                        total++;
                    }
                } catch (RuntimeException e) {
                    log.warn("No se pudieron leer las tendencias {} {}: {}", pais, formato, e.getMessage());
                }
            }
        }
        return total;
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
