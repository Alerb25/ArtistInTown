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

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaResponse;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class ArtistaService {

    private static final String API_URL = "https://www.theaudiodb.com/api/v1/json/123";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    // el JsonMapper (Jackson 3) que configura Spring Boot
    private final JsonMapper jsonMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public List<ArtistaResponse> buscarPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del artista es obligatorio");
        }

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

    public ArtistaResponse buscarPorId(String id) {
        if (id == null || id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id externo del artista es obligatorio");
        }

        JsonNode artistas = consultar(API_URL + "/artist.php?i=" + URLEncoder.encode(id, StandardCharsets.UTF_8))
                .path("artists");
        if (!artistas.isArray() || artistas.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Artista externo no encontrado");
        }
        return mapear(artistas.get(0));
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
