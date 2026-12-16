package com.artsistintown.demo.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ArtistaService {

    private static final String API_URL = "https://www.theaudiodb.com/api/v1/json/123";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public List<ArtistaResponse> buscarPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del artista es obligatorio");
        }

        String encoded = URLEncoder.encode(nombre.trim(), StandardCharsets.UTF_8).replace("+", "%20");
        JsonNode root = consultar(API_URL + "/search.php?s=" + encoded);
        JsonNode artistas = root.get("artists");
        if (artistas == null || artistas.isNull() || !artistas.isArray()) {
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

        JsonNode root = consultar(API_URL + "/artist.php?i=" + URLEncoder.encode(id, StandardCharsets.UTF_8));
        JsonNode artistas = root.get("artists");
        if (artistas == null || artistas.isNull() || !artistas.isArray() || artistas.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Artista externo no encontrado");
        }
        return mapear(artistas.get(0));
    }

    private JsonNode consultar(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .GET()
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
            return objectMapper.readTree(response.body());
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo consultar la API externa de artistas", e);
        }
    }

    private ArtistaResponse mapear(JsonNode artista) {
        return new ArtistaResponse(
                artista.path("idArtist").asText(),
                artista.path("strArtist").asText(),
                artista.path("strGenre").asText(),
                artista.path("strArtistThumb").asText(),
                artista.path("strBiographyEN").asText(),
                artista.path("intCharted").isInt()
                        ? artista.path("intCharted").asInt()
                        : 0);
    }
}
