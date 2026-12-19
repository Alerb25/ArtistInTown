package com.artsistintown.demo.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaResponse;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Llamadas a la API de TheAudioDB. Con la clave gratuita: la busqueda solo encuentra
 * nombres exactos, cada llamada devuelve como mucho 1 resultado y el limite es de
 * 30 peticiones por minuto.
 */
@Component
@RequiredArgsConstructor
public class TheAudioDbCliente {

    private static final String API_URL = "https://www.theaudiodb.com/api/v1/json/123";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    /** Artista de una lista de tendencias: solo trae el id y el nombre. */
    public record ArtistaTendencia(String artistaId, String nombre) {
    }

    // el JsonMapper (Jackson 3) que configura Spring Boot
    private final JsonMapper jsonMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    // nombre exacto (sin distinguir mayusculas ni tildes)
    public List<ArtistaResponse> buscarPorNombre(String nombre) {
        String encoded = URLEncoder.encode(nombre.trim(), StandardCharsets.UTF_8).replace("+", "%20");
        JsonNode artistas = consultar(API_URL + "/search.php?s=" + encoded).path("artists");
        if (!artistas.isArray()) {
            return List.of();
        }
        List<ArtistaResponse> respuestas = new ArrayList<>();
        for (JsonNode artista : artistas) {
            respuestas.add(mapear(artista));
        }
        return respuestas;
    }

    public Optional<ArtistaResponse> buscarPorId(String id) {
        JsonNode artistas = consultar(API_URL + "/artist.php?i=" + URLEncoder.encode(id, StandardCharsets.UTF_8))
                .path("artists");
        if (!artistas.isArray() || artistas.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(mapear(artistas.get(0)));
    }

    // pais: us, gb...; formato: singles o albums
    public List<ArtistaTendencia> tendencias(String pais, String formato) {
        JsonNode lista = consultar(API_URL + "/trending.php?country=" + pais + "&type=itunes&format=" + formato)
                .path("trending");
        List<ArtistaTendencia> resultado = new ArrayList<>();
        if (lista.isArray()) {
            for (JsonNode t : lista) {
                String id = texto(t, "idArtist");
                String nombre = texto(t, "strArtist");
                if (id != null && nombre != null) {
                    resultado.add(new ArtistaTendencia(id, nombre));
                }
            }
        }
        return resultado;
    }

    private JsonNode consultar(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .GET()
                    .timeout(TIMEOUT)
                    .header("Accept", "application/json")
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Artista externo no encontrado");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Error al consultar la API externa de artistas");
            }
            return jsonMapper.readTree(response.body());
        } catch (ResponseStatusException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo consultar la API externa de artistas", e);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo consultar la API externa de artistas", e);
        }
    }

    // TheAudioDB devuelve todos los valores como texto (tambien los numeros) y null
    // en los campos que no tiene
    ArtistaResponse mapear(JsonNode artista) {
        String biografia = texto(artista, "strBiographyES");
        if (biografia == null) {
            biografia = texto(artista, "strBiographyEN");
        }
        return new ArtistaResponse(
                texto(artista, "idArtist"),
                texto(artista, "strArtist"),
                texto(artista, "strGenre"),
                texto(artista, "strArtistThumb"),
                biografia,
                texto(artista, "strCountry"),
                entero(artista, "intCharted"));
    }

    private static String texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.path(campo);
        if (valor.isNull() || valor.isMissingNode()) {
            return null;
        }
        String texto = valor.asString().trim();
        return texto.isEmpty() ? null : texto;
    }

    private static int entero(JsonNode nodo, String campo) {
        String texto = texto(nodo, campo);
        if (texto == null) {
            return 0;
        }
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
