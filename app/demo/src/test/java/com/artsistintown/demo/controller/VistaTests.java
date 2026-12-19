package com.artsistintown.demo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.artsistintown.demo.dto.ArtistaResponse;
import com.artsistintown.demo.dto.EntradaRequest;
import com.artsistintown.demo.model.Concierto;
import com.artsistintown.demo.model.Usuario;
import com.artsistintown.demo.repository.ConciertoRepository;
import com.artsistintown.demo.repository.EntradaRepository;
import com.artsistintown.demo.repository.UsuarioRepository;
import com.artsistintown.demo.service.ArtistaService;
import com.artsistintown.demo.service.EntradaService;
import com.artsistintown.demo.service.UsuarioService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VistaTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UsuarioService usuarioService;
    @Autowired
    EntradaService entradaService;
    @Autowired
    UsuarioRepository usuarios;
    @Autowired
    ConciertoRepository conciertos;
    @Autowired
    EntradaRepository entradas;
    // los tests no llaman a TheAudioDB
    @MockitoBean
    ArtistaService artistaService;

    Usuario ana;
    Long madrid;
    Long barcelona;

    @BeforeEach
    void crearDatos() {
        ana = usuarioService.obtenerOCrear("ana@x.com", "Ana");
        madrid = concierto("111", "Coldplay", "Madrid", LocalDate.now().plusDays(10), 40);
        barcelona = concierto("222", "Rosalía", "Barcelona", LocalDate.now().plusDays(20), 60);
        concierto("111", "Coldplay", "Madrid", LocalDate.now().minusDays(5), 30);
        when(artistaService.buscarPorId(anyString())).thenAnswer(inv -> artista(inv.getArgument(0)));
    }

    @Test
    void elInicioMuestraLosProximosConciertosYArtistas() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Coldplay"), containsString("Rosalía"),
                        containsString("40,00 €"), containsString("Iniciar sesión"))));
    }

    @Test
    void losConciertosSeFiltranYPorDefectoSoloLosProximos() throws Exception {
        mvc.perform(get("/conciertos"))
                .andExpect(model().attribute("pagina", hasProperty("totalElements", is(2L))));
        mvc.perform(get("/conciertos").param("ciudad", "madrid"))
                .andExpect(model().attribute("pagina", hasProperty("totalElements", is(1L))));
        mvc.perform(get("/conciertos").param("artista", "rosa"))
                .andExpect(model().attribute("pagina", hasProperty("totalElements", is(1L))));
        mvc.perform(get("/conciertos").param("desde", LocalDate.now().minusDays(30).toString()))
                .andExpect(model().attribute("pagina", hasProperty("totalElements", is(3L))));
        mvc.perform(get("/conciertos").param("orden", "precioDesc"))
                .andExpect(content().string(containsString("Rosalía")));
    }

    @Test
    void sinSesionElConciertoInvitaAIniciarSesion() throws Exception {
        mvc.perform(get("/conciertos/" + madrid)).andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Coldplay en Madrid"),
                        containsString("Inicia sesión para obtener tu entrada"))));
    }

    @Test
    void unUsuarioConsigueYCancelaSuEntradaDesdeLaWeb() throws Exception {
        mvc.perform(post("/conciertos/" + madrid + "/entrada").with(comoAna()).with(csrf()))
                .andExpect(redirectedUrl("/conciertos/" + madrid))
                .andExpect(flash().attributeExists("exito"));
        var entrada = entradaService.deUsuarioYConcierto(ana.getUsuarioId(), madrid).orElseThrow();

        mvc.perform(get("/conciertos/" + madrid).with(comoAna()))
                .andExpect(content().string(allOf(
                        containsString(entrada.codigoEntrada()), containsString("Cancelar entrada"))));
        mvc.perform(get("/mi-cuenta").with(comoAna()))
                .andExpect(content().string(containsString(entrada.codigoEntrada())));

        // la segunda vez no se duplica: mensaje de error
        mvc.perform(post("/conciertos/" + madrid + "/entrada").with(comoAna()).with(csrf()))
                .andExpect(flash().attribute("error", "Ya tienes entrada para este concierto"));

        mvc.perform(post("/entradas/" + entrada.entradaId() + "/cancelar").param("volver", "https://otra-web.com")
                .with(comoAna()).with(csrf()))
                .andExpect(redirectedUrl("/mi-cuenta"));
        assertThat(entradas.count()).isZero();
    }

    @Test
    void nadieCancelaLaEntradaDeOtro() throws Exception {
        Long luis = usuarioService.obtenerOCrear("luis@x.com", "Luis").getUsuarioId();
        Long deLuis = entradaService.marcarAsistencia(new EntradaRequest(luis, madrid)).entradaId();

        mvc.perform(post("/entradas/" + deLuis + "/cancelar").with(comoAna()).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void lasAccionesExigenSesion() throws Exception {
        // un navegador (Accept: text/html) va a la pagina de login
        mvc.perform(post("/conciertos/" + madrid + "/entrada").accept("text/html").with(csrf()))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/mi-cuenta").accept("text/html")).andExpect(redirectedUrl("/login"));
        assertThat(entradas.count()).isZero();
    }

    @Test
    void unUsuarioSigueYDejaDeSeguirArtistas() throws Exception {
        mvc.perform(post("/artistas/111/seguir").with(comoAna()).with(csrf()))
                .andExpect(redirectedUrl("/artistas/111"));
        assertThat(usuarios.findById(ana.getUsuarioId()).orElseThrow().getFavoritos()).containsExactly("111");

        mvc.perform(get("/artistas/111").with(comoAna()))
                .andExpect(model().attribute("siguiendo", true))
                .andExpect(model().attribute("seguidores", 1L))
                .andExpect(content().string(containsString("Dejar de seguir")));

        mvc.perform(post("/artistas/111/dejar-de-seguir").with(comoAna()).with(csrf()));
        assertThat(usuarios.findById(ana.getUsuarioId()).orElseThrow().getFavoritos()).isEmpty();
    }

    @Test
    void laBarraMuestraAlUsuarioConSesion() throws Exception {
        mvc.perform(get("/").with(comoAna()))
                .andExpect(content().string(allOf(
                        containsString("Ana"), containsString("Cerrar sesión"),
                        not(containsString("href=\"/admin\"")))));
    }

    @Test
    void elBuscadorDeArtistasUsaTheAudioDB() throws Exception {
        when(artistaService.buscarPorNombre("cold")).thenReturn(List.of(artista("111")));
        mvc.perform(get("/artistas").param("nombre", "cold"))
                .andExpect(content().string(allOf(containsString("Artista 111"), containsString("/artistas/111"))));
    }

    @Test
    void laBusquedaEnviadaJuntaTheAudioDBYElCatalogo() throws Exception {
        when(artistaService.buscarPorNombre("cold")).thenReturn(List.of(artista("111")));
        when(artistaService.buscarEnCatalogo("cold", 24)).thenReturn(List.of(artista("111"), artista("333")));
        mvc.perform(get("/artistas").param("nombre", "cold"))
                .andExpect(model().attribute("resultados", List.of(artista("111"), artista("333"))));
    }

    @Test
    void mientrasSeEscribeSoloSeDevuelveElPanelConElCatalogo() throws Exception {
        when(artistaService.buscarEnCatalogo("ros", 24)).thenReturn(List.of(artista("222")));
        mvc.perform(get("/artistas/resultados").param("nombre", "ros"))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("Artista 222"), containsString("/artistas/222"),
                        not(containsString("<nav")), not(containsString("<html")))));
        verify(artistaService, never()).buscarPorNombre(anyString());

        // sin texto vuelve el panel inicial con el catalogo
        when(artistaService.catalogo(12)).thenReturn(List.of(artista("555")));
        mvc.perform(get("/artistas/resultados").param("nombre", ""))
                .andExpect(content().string(allOf(containsString("Artista 555"), containsString("Coldplay"))));
    }

    @Test
    void elAdministradorEditaUsuarios() throws Exception {
        mvc.perform(get("/admin/usuarios").param("busqueda", "ana").with(comoAdmin()))
                .andExpect(content().string(containsString("ana@x.com")));
        mvc.perform(get("/admin/usuarios/" + ana.getUsuarioId() + "/editar").with(comoAdmin()))
                .andExpect(content().string(containsString("value=\"ana@x.com\"")));

        mvc.perform(post("/admin/usuarios/" + ana.getUsuarioId()).with(comoAdmin()).with(csrf())
                .param("nombreUsuario", "Ana B").param("email", "ana@x.com").param("rol", "Invitado"))
                .andExpect(redirectedUrl("/admin/usuarios"));
        assertThat(usuarios.findById(ana.getUsuarioId()).orElseThrow().getRol()).isEqualTo("Invitado");

        // con errores vuelve a mostrar el formulario
        mvc.perform(post("/admin/usuarios/" + ana.getUsuarioId()).with(comoAdmin()).with(csrf())
                .param("nombreUsuario", "").param("email", "no-es-email").param("rol", "Invitado"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nombreUsuario", "email"));
    }

    @Test
    void elPanelAvisaSiElUsuarioTieneEntradas() throws Exception {
        entradaService.marcarAsistencia(new EntradaRequest(ana.getUsuarioId(), madrid));
        mvc.perform(post("/admin/usuarios/" + ana.getUsuarioId() + "/eliminar").with(comoAdmin()).with(csrf()))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("error", "El usuario tiene entradas: cancélalas antes de eliminarlo"));
        assertThat(usuarios.existsById(ana.getUsuarioId())).isTrue();
    }

    @Test
    void elAdministradorGestionaConciertos() throws Exception {
        mvc.perform(get("/admin/conciertos").with(comoAdmin()))
                .andExpect(content().string(containsString("Coldplay")));

        when(artistaService.buscarPorNombre("rosa")).thenReturn(List.of(artista("222")));
        mvc.perform(get("/admin/conciertos/nuevo").param("buscar", "rosa").with(comoAdmin()))
                .andExpect(content().string(containsString("artistaId=222")));

        mvc.perform(post("/admin/conciertos").with(comoAdmin()).with(csrf())
                .param("artistaId", "222").param("fecha", "2030-05-01").param("ciudad", "Bilbao")
                .param("recinto", "BEC").param("precio", "25.5"))
                .andExpect(redirectedUrl("/admin/conciertos"));
        assertThat(conciertos.findAll()).anyMatch(c -> c.getCiudad().equals("Bilbao")
                && c.getNombreArtista().equals("Artista 222"));

        mvc.perform(post("/admin/conciertos").with(comoAdmin()).with(csrf())
                .param("artistaId", "222").param("ciudad", "Bilbao").param("recinto", "BEC").param("precio", "-1"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "fecha", "precio"));

        mvc.perform(post("/admin/conciertos/" + barcelona + "/eliminar").with(comoAdmin()).with(csrf()))
                .andExpect(flash().attribute("exito", "Concierto eliminado"));
        assertThat(conciertos.existsById(barcelona)).isFalse();
    }

    @Test
    void lasEstadisticasSonReales() throws Exception {
        usuarioService.seguir(ana.getUsuarioId(), "111");
        mvc.perform(get("/admin/estadisticas").with(comoAdmin())).andExpect(status().isOk())
                .andExpect(model().attribute("totalConciertos", 3L))
                .andExpect(content().string(allOf(containsString("Artista 111"), containsString("Artistas más seguidos"))));
    }

    @Test
    void lasPaginasDeAdminNoEnlazanARutasInexistentes() throws Exception {
        for (String ruta : List.of("/admin", "/admin/dashboard", "/admin/usuarios", "/admin/estadisticas",
                "/admin/conciertos", "/admin/logs")) {
            mvc.perform(get(ruta).with(comoAdmin())).andExpect(status().isOk())
                    .andExpect(content().string(allOf(
                            not(containsString("/admin/importar")),
                            not(containsString("/registro")), not(containsString("/confirmacion")))));
        }
    }

    private UserRequestPostProcessor comoAna() {
        return user(ana.getUsuarioId().toString()).roles("Registrado");
    }

    private static UserRequestPostProcessor comoAdmin() {
        return user("0").roles("Administrador");
    }

    private Long concierto(String artistaId, String nombre, String ciudad, LocalDate fecha, double precio) {
        Concierto c = new Concierto();
        c.setArtistaId(artistaId);
        c.setNombreArtista(nombre);
        c.setFecha(fecha);
        c.setCiudad(ciudad);
        c.setRecinto("Sala");
        c.setPrecio(precio);
        return conciertos.save(c).getConciertoId();
    }

    private static ArtistaResponse artista(String id) {
        return new ArtistaResponse(id, "Artista " + id, "Pop", null, "Biografía", null, 0);
    }
}
