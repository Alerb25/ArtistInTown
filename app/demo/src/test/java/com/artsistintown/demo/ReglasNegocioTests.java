package com.artsistintown.demo;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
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
class ReglasNegocioTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UsuarioService usuarioService;
    @Autowired
    EntradaService entradaService;
    @Autowired
    ConciertoRepository conciertos;

    Long ana;
    Long concierto;

    @BeforeEach
    void crearDatos() {
        ana = usuarioService.obtenerOCrear("ana@x.com", "Ana").getUsuarioId();
        concierto = concierto(LocalDate.now().plusDays(10));
    }

    @Test
    void noSeEliminaUnUsuarioConEntradas() throws Exception {
        entradaService.marcarAsistencia(new EntradaRequest(ana, concierto));
        comoAdmin(delete("/api/usuarios/" + ana)).andExpect(status().isConflict());
    }

    @Test
    void noSeEliminaUnConciertoConEntradas() throws Exception {
        entradaService.marcarAsistencia(new EntradaRequest(ana, concierto));
        comoAdmin(delete("/api/conciertos/" + concierto)).andExpect(status().isConflict());
    }

    @Test
    void noHayEntradasParaConciertosPasados() throws Exception {
        Long pasado = concierto(LocalDate.now().minusDays(1));
        comoAdmin(post("/api/entradas").content("{\"usuarioId\":%d,\"conciertoId\":%d}".formatted(ana, pasado)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void losTextosDemasiadoLargosSonUn400() throws Exception {
        String nombreLargo = "a".repeat(51);
        comoAdmin(put("/api/usuarios/" + ana).content(usuario(nombreLargo, "ana@x.com")))
                .andExpect(status().isBadRequest());
        String concierto = "{\"artistaId\":\"1\",\"fecha\":\"2030-01-01\",\"ciudad\":\"%s\",\"recinto\":\"Sala\",\"precio\":10}"
                .formatted("c".repeat(51));
        comoAdmin(post("/api/conciertos").content(concierto)).andExpect(status().isBadRequest());
    }

    @Test
    void elEmailRepetidoSeDetectaSinDistinguirMayusculas() throws Exception {
        comoAdmin(post("/api/usuarios").content(usuario("Otra", "ANA@x.com"))).andExpect(status().isConflict());
        Long luis = usuarioService.obtenerOCrear("luis@x.com", "Luis").getUsuarioId();
        comoAdmin(put("/api/usuarios/" + luis).content(usuario("Luis", "Ana@X.com"))).andExpect(status().isConflict());
    }

    @Test
    void lasPaginasTienenUnJsonEstable() throws Exception {
        mvc.perform(get("/api/conciertos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    private Long concierto(LocalDate fecha) {
        Concierto c = new Concierto();
        c.setArtistaId("1");
        c.setNombreArtista("Artista");
        c.setFecha(fecha);
        c.setCiudad("Madrid");
        c.setRecinto("Sala");
        c.setPrecio(10);
        return conciertos.save(c).getConciertoId();
    }

    private ResultActions comoAdmin(MockHttpServletRequestBuilder peticion) throws Exception {
        return mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON)
                .with(user("0").roles("Administrador")).with(csrf()));
    }

    private static String usuario(String nombre, String email) {
        return "{\"nombreUsuario\":\"%s\",\"email\":\"%s\",\"rol\":\"Registrado\"}".formatted(nombre, email);
    }
}
