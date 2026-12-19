package com.artsistintown.demo.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Llamadas a la API de SeatGeek (https://platform.seatgeek.com). Se autentica con el
 * client_id de la aplicacion creada en seatgeek.com/account/develop. Sin client_id
 * (seatgeek.client-id vacio) no se hace ninguna llamada.
 */
@Component
public class SeatGeekCliente {

    private static final String API_URL = "https://api.seatgeek.com/2/events";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    // eventos por peticion
    private static final int TAMANYO = 100;

    /**
     * Evento de SeatGeek con los datos que usa un concierto; artistas son los nombres de
     * sus participantes. No incluye precio: SeatGeek lo da en dolares.
     */
    public record EventoSeatGeek(String id, LocalDate fecha, String ciudad, String recinto, String url,
            List<String> artistas, boolean cancelado) {
    }

    private final JsonMapper jsonMapper;
    private final String clientId;
    private final String pais;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public SeatGeekCliente(JsonMapper jsonMapper,
            @Value("${seatgeek.client-id:}") String clientId,
            @Value("${seatgeek.pais:}") String pais) {
        this.jsonMapper = jsonMapper;
        this.clientId = clientId == null ? "" : clientId.trim();
        this.pais = pais == null ? "" : pais.trim().toUpperCase(Locale.ROOT);
    }

    public boolean configurado() {
        return !clientId.isEmpty();
    }

    // proximos conciertos que encuentra la busqueda por el nombre del artista (tambien de
    // otros artistas con nombres parecidos: hay que comprobar los participantes)
    public List<EventoSeatGeek> conciertosDe(String artista) {
        if (!configurado()) {
            return List.of();
        }
        StringBuilder url = new StringBuilder(API_URL)
                .append("?client_id=").append(codificar(clientId))
                .append("&q=").append(codificar(artista))
                .append("&taxonomies.name=concert")
                .append("&sort=datetime_local.asc")
                .append("&per_page=").append(TAMANYO);
        if (!pais.isEmpty()) {
            url.append("&venue.country=").append(codificar(pais));
        }
        JsonNode eventos = consultar(url.toString()).path("events");
        List<EventoSeatGeek> resultado = new ArrayList<>();
        if (eventos.isArray()) {
            for (JsonNode evento : eventos) {
                EventoSeatGeek e = mapear(evento);
                if (e != null) {
                    resultado.add(e);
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
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "SeatGeek respondio con el estado " + response.statusCode());
            }
            return jsonMapper.readTree(response.body());
        } catch (ResponseStatusException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo consultar SeatGeek", e);
        } catch (Exception e) {
            // el mensaje no incluye la URL: lleva el client_id
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo consultar SeatGeek");
        }
    }

    // null si al evento le falta algo imprescindible para un concierto (fecha, ciudad o
    // recinto); con date_tbd la fecha aun no esta decidida
    EventoSeatGeek mapear(JsonNode evento) {
        String id = texto(evento, "id");
        LocalDate fecha = evento.path("date_tbd").asBoolean(false) ? null : fecha(texto(evento, "datetime_local"));
        JsonNode recinto = evento.path("venue");
        String nombreRecinto = texto(recinto, "name");
        String ciudad = texto(recinto, "city");
        if (id == null || fecha == null || nombreRecinto == null || ciudad == null) {
            return null;
        }

        List<String> artistas = new ArrayList<>();
        for (JsonNode participante : evento.path("performers")) {
            String nombre = texto(participante, "name");
            if (nombre != null) {
                artistas.add(nombre);
            }
        }
        String estado = texto(evento, "status");
        boolean cancelado = estado != null && estado.toLowerCase(Locale.ROOT).startsWith("cancel");
        return new EventoSeatGeek(id, fecha, ciudad, nombreRecinto, texto(evento, "url"), artistas, cancelado);
    }

    // datetime_local: "2027-06-12T20:00:00"
    private static LocalDate fecha(String texto) {
        if (texto == null || texto.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(texto.substring(0, 10));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.path(campo);
        if (valor.isNull() || valor.isMissingNode()) {
            return null;
        }
        String texto = valor.asString().trim();
        return texto.isEmpty() ? null : texto;
    }

    private static String codificar(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
