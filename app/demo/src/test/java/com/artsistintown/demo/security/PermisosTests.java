package com.artsistintown.demo.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.dto.EntradaRequest;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.service.EntradaService;
import com.artsistintown.demo.service.UsuarioService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PermisosTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UsuarioService usuarioService;
    @Autowired
    EntradaService entradaService;
    @Autowired
    ConciertoRepository conciertos;

    Long ana;
    Long luis;
    Long concierto;

    @BeforeEach
    void crearDatos() {
        ana = usuarioService.obtenerOCrear("ana@x.com", "Ana").getUsuarioId();
        luis = usuarioService.obtenerOCrear("luis@x.com", "Luis").getUsuarioId();
        Concierto c = new Concierto();
        c.setArtistaId("1");
        c.setNombreArtista("Artista");
        c.setFecha(LocalDate.of(2030, 1, 1));
        c.setCiudad("Madrid");
        c.setRecinto("Sala");
        c.setPrecio(10);
        concierto = conciertos.save(c).getConciertoId();
    }

    @Test
    void soloElAdministradorGestionaConciertos() throws Exception {
        String json = "{\"artistaId\":\"1\",\"fecha\":\"2030-01-01\",\"ciudad\":\"Madrid\",\"recinto\":\"Sala\",\"precio\":10}";
        comoAna(post("/api/conciertos").content(json), 403);
        comoAna(put("/api/conciertos/" + concierto).content(json), 403);
        comoAna(delete("/api/conciertos/" + concierto), 403);
        comoAdmin(delete("/api/conciertos/" + concierto), 204);
    }

    @Test
    void soloElAdministradorListaYCreaUsuarios() throws Exception {
        comoAna(get("/api/usuarios"), 403);
        comoAna(post("/api/usuarios").content(usuario("Eva", "eva@x.com", "Registrado")), 403);
        comoAdmin(get("/api/usuarios"), 200);
        comoAdmin(post("/api/usuarios").content(usuario("Eva", "eva@x.com", "Registrado")), 201);
    }

    @Test
    void cadaUsuarioSoloAccedeASuPerfilYFavoritos() throws Exception {
        comoAna(get("/api/usuarios/" + ana), 200);
        comoAna(get("/api/usuarios/" + ana + "/favoritos"), 200);
        comoAna(delete("/api/usuarios/" + ana + "/favoritos/1"), 204);

        comoAna(get("/api/usuarios/" + luis), 403);
        comoAna(put("/api/usuarios/" + luis).content(usuario("X", "luis@x.com", "Registrado")), 403);
        comoAna(get("/api/usuarios/" + luis + "/favoritos"), 403);
        comoAna(post("/api/usuarios/" + luis + "/favoritos/1"), 403);
        comoAna(delete("/api/usuarios/" + luis + "/favoritos/1"), 403);
        comoAna(delete("/api/usuarios/" + luis), 403);

        comoAna(delete("/api/usuarios/" + ana), 204);
        comoAdmin(get("/api/usuarios/" + luis), 200);
    }

    @Test
    void nadieSeCambiaElRolNiElEmail() throws Exception {
        String url = "/api/usuarios/" + ana;
        comoAna(put(url).content(usuario("Ana 2", "ana@x.com", "Registrado")), 200);
        comoAna(put(url).content(usuario("Ana", "ana@x.com", "Administrador")), 403);
        comoAna(put(url).content(usuario("Ana", "victima@x.com", "Registrado")), 403);
        comoAdmin(put(url).content(usuario("Ana", "nuevo@x.com", "Administrador")), 200);
    }

    @Test
    void cadaUsuarioSoloGestionaSusEntradas() throws Exception {
        Long deLuis = entradaService.marcarAsistencia(new EntradaRequest(luis, concierto)).entradaId();

        comoAna(get("/api/entradas/" + deLuis), 403);
        comoAna(delete("/api/entradas/" + deLuis), 403);
        comoAna(get("/api/entradas/usuario/" + luis), 403);
        comoAna(post("/api/entradas").content(entrada(luis)), 403);

        comoAna(post("/api/entradas").content(entrada(ana)), 201);
        comoAna(get("/api/entradas/usuario/" + ana), 200);
        Long deAna = entradaService.deUsuario(ana, Pageable.unpaged())
                .getContent().getFirst().entradaId();
        comoAna(get("/api/entradas/" + deAna), 200);
        comoAna(delete("/api/entradas/" + deAna), 204);
        // una entrada que no existe se trata como ajena: no revela que ids existen
        comoAna(get("/api/entradas/" + deAna), 403);
        comoAdmin(get("/api/entradas/" + deAna), 404);

        comoAdmin(delete("/api/entradas/" + deLuis), 204);
    }

    private void comoAna(MockHttpServletRequestBuilder peticion, int estado) throws Exception {
        pedir(peticion, ana.toString(), "Registrado", estado);
    }

    private void comoAdmin(MockHttpServletRequestBuilder peticion, int estado) throws Exception {
        pedir(peticion, "0", "Administrador", estado);
    }

    private void pedir(MockHttpServletRequestBuilder peticion, String id, String rol, int estado) throws Exception {
        mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).with(user(id).roles(rol)).with(csrf()))
                .andExpect(status().is(estado));
    }

    private static String usuario(String nombre, String email, String rol) {
        return "{\"nombreUsuario\":\"%s\",\"email\":\"%s\",\"rol\":\"%s\"}".formatted(nombre, email, rol);
    }

    private String entrada(Long usuarioId) {
        return "{\"usuarioId\":%d,\"conciertoId\":%d}".formatted(usuarioId, concierto);
    }
}
