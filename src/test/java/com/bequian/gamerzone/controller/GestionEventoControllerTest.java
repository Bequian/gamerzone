package com.bequian.gamerzone.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.model.Evento;
import com.bequian.gamerzone.repository.EventoRepository;
import com.bequian.gamerzone.service.EventoService;

/**
 * [Privada - ORGANIZADOR o ADMIN] Crear, editar y eliminar eventos desde el sitio web:
 * control de acceso por rol, CSRF obligatorio y validación en el servidor.
 */
@SpringBootTest
@AutoConfigureMockMvc
class GestionEventoControllerTest {

    private static final RequestPostProcessor ORGANIZADOR = user("organizador").roles("USER", "ORGANIZADOR");
    private static final RequestPostProcessor ADMIN = user("admin").roles("USER", "ADMIN");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private EventoRepository eventoRepository;

    private static MockHttpServletRequestBuilder conDatos(MockHttpServletRequestBuilder peticion, String titulo) {
        return peticion.param("titulo", titulo).param("categoria", "Torneo")
                .param("descripcion", "Evento creado desde la web")
                .param("fecha", LocalDate.now().plusDays(20).toString()).param("hora", "19:30")
                .param("ubicacion", "Santiago").param("direccion", "Av. Prueba 100")
                .param("organizadores", "Club Uno\nClub Dos").param("expositores", "")
                .param("comida", "true").param("destacado", "true");
    }

    @Test
    void soloOrganizadoresYAdministradoresGestionanEventos() throws Exception {
        mockMvc.perform(get("/eventos/nuevo")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/eventos/nuevo").with(user("user").roles("USER"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/eventos/1/editar").with(user("empresa").roles("USER", "EMPRESA")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/eventos/1/eliminar").with(user("user").roles("USER")).with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/eventos/nuevo").with(ORGANIZADOR))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/form"))
                .andExpect(model().attribute("eventoId", Matchers.nullValue()))
                .andExpect(content().string(Matchers.containsString("Nuevo evento")));
    }

    @Test
    void crearUnEventoLoPublicaYRedirigeAlDetalle() throws Exception {
        mockMvc.perform(conDatos(post("/eventos/nuevo"), "Evento web nuevo").with(ORGANIZADOR).with(csrf()))
                .andExpect(redirectedUrlPattern("/eventos/*"))
                .andExpect(flash().attribute("mensajeEvento", "Evento publicado."));

        Evento creado = eventoRepository.findAll().stream()
                .filter(e -> e.getTitulo().equals("Evento web nuevo")).findFirst().orElseThrow();
        assertThat(creado.getOrganizadores()).containsExactly("Club Uno", "Club Dos");
        assertThat(creado.getServicios().comida()).isTrue();
        assertThat(creado.isDestacado()).isTrue();
    }

    @Test
    void datosInvalidosVuelvenAlFormularioConLosErrores() throws Exception {
        mockMvc.perform(post("/eventos/nuevo").with(ORGANIZADOR).with(csrf())
                        .param("titulo", "").param("fecha", "2020-01-01").param("organizadores", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/form"))
                .andExpect(model().attributeHasFieldErrors("evento", "titulo", "fecha", "organizadoresValidos"))
                .andExpect(content().string(Matchers.containsString("La fecha no puede estar en el pasado")));
    }

    @Test
    void editarUnEventoExistente() throws Exception {
        Long id = eventoService.crear(DatosPrueba.eventoRequest("Evento para editar web")).getId();

        mockMvc.perform(get("/eventos/" + id + "/editar").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(model().attribute("eventoId", id))
                .andExpect(content().string(Matchers.containsString("Evento para editar web")));

        mockMvc.perform(conDatos(post("/eventos/" + id + "/editar"), "Evento editado web").with(ADMIN).with(csrf()))
                .andExpect(redirectedUrl("/eventos/" + id))
                .andExpect(flash().attribute("mensajeEvento", "Cambios guardados."));
        assertThat(eventoRepository.findById(id).orElseThrow().getTitulo()).isEqualTo("Evento editado web");

        mockMvc.perform(post("/eventos/" + id + "/editar").with(ADMIN).with(csrf()).param("titulo", ""))
                .andExpect(status().isOk())
                .andExpect(model().attribute("eventoId", id))
                .andExpect(model().attributeHasFieldErrors("evento", "titulo"));
    }

    @Test
    void eliminarUnEventoYEventosInexistentes() throws Exception {
        Long id = eventoService.crear(DatosPrueba.eventoRequest("Evento para eliminar web")).getId();

        mockMvc.perform(post("/eventos/" + id + "/eliminar").with(ORGANIZADOR))
                .andExpect(status().isForbidden());   // sin CSRF
        mockMvc.perform(post("/eventos/" + id + "/eliminar").with(ORGANIZADOR).with(csrf()))
                .andExpect(redirectedUrl("/eventos"))
                .andExpect(flash().attribute("mensajeEvento", "Evento eliminado."));
        assertThat(eventoRepository.findById(id)).isEmpty();

        mockMvc.perform(post("/eventos/" + id + "/eliminar").with(ORGANIZADOR).with(csrf()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/eventos/" + id + "/editar").with(ORGANIZADOR)).andExpect(status().isNotFound());
        mockMvc.perform(conDatos(post("/eventos/" + id + "/editar"), "X").with(ORGANIZADOR).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void losBotonesSoloAparecenParaQuienPuedeGestionar() throws Exception {
        Long id = eventoService.crear(DatosPrueba.eventoRequest("Evento con botones")).getId();

        mockMvc.perform(get("/eventos/" + id).with(ORGANIZADOR))
                .andExpect(content().string(Matchers.containsString("Editar evento")));
        mockMvc.perform(get("/eventos/" + id).with(user("user").roles("USER")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Editar evento"))));
        mockMvc.perform(get("/eventos").with(ORGANIZADOR))
                .andExpect(content().string(Matchers.containsString("+ Nuevo evento")));
        mockMvc.perform(get("/eventos"))
                .andExpect(content().string(Matchers.not(Matchers.containsString("+ Nuevo evento"))));
    }
}
