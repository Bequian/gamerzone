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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.api.dto.ComentarioRequest;
import com.bequian.gamerzone.model.EstadoComentario;
import com.bequian.gamerzone.repository.ComentarioRepository;
import com.bequian.gamerzone.service.ComentarioService;
import com.bequian.gamerzone.service.EventoService;

/**
 * [Privada - ADMIN] Panel web de moderación de comentarios: acceso solo para ADMIN, CSRF obligatorio
 * y acciones aprobar / rechazar / eliminar.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ModeracionControllerTest {

    private static final String RUTA = "/admin/comentarios";
    private static final RequestPostProcessor ADMIN = user("admin").roles("USER", "ADMIN");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ComentarioService comentarioService;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private ComentarioRepository comentarioRepository;

    private Long comentarioEnRevision(String texto) {
        long evento = eventoService.crear(DatosPrueba.eventoRequest("Evento moderación web")).getId();
        return comentarioService.guardar(evento, "user", new ComentarioRequest(texto, 2)).comentario().id();
    }

    @Test
    void soloAdminPuedeEntrar() throws Exception {
        mockMvc.perform(get(RUTA)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get(RUTA).with(user("user").roles("USER"))).andExpect(status().isForbidden());
        mockMvc.perform(get(RUTA).with(user("organizador").roles("USER", "ORGANIZADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void muestraLosComentariosEnRevisionPorDefecto() throws Exception {
        comentarioEnRevision("El organizador es un idiota");

        mockMvc.perform(get(RUTA).with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/comentarios"))
                .andExpect(model().attribute("filtro", "PENDIENTE"))
                .andExpect(model().attributeExists("resumen", "motivos"))
                .andExpect(content().string(Matchers.containsString("El organizador es un idiota")))
                .andExpect(content().string(Matchers.containsString("Aprobar y publicar")));
    }

    @Test
    void cadaPestanaYUnFiltroInvalidoVuelveAPendientes() throws Exception {
        for (String filtro : new String[] {"DENUNCIADOS", "PUBLICADO", "RECHAZADO", "TODOS"}) {
            mockMvc.perform(get(RUTA).param("estado", filtro).with(ADMIN))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("filtro", filtro));
        }
        mockMvc.perform(get(RUTA).param("estado", "<script>").with(ADMIN))
                .andExpect(model().attribute("filtro", "PENDIENTE"));
    }

    @Test
    void aprobarRechazarYEliminar() throws Exception {
        Long id = comentarioEnRevision("visiten www.spam-gamer.com");

        mockMvc.perform(post(RUTA + "/" + id + "/rechazar").with(ADMIN).with(csrf())
                        .param("motivo", "Publicidad no permitida").param("estado", "PENDIENTE"))
                .andExpect(redirectedUrl(RUTA + "?estado=PENDIENTE"))
                .andExpect(flash().attributeExists("mensaje"));
        assertThat(comentarioRepository.findById(id).orElseThrow().getEstado()).isEqualTo(EstadoComentario.RECHAZADO);

        mockMvc.perform(post(RUTA + "/" + id + "/aprobar").with(ADMIN).with(csrf()).param("estado", "RECHAZADO"))
                .andExpect(redirectedUrl(RUTA + "?estado=RECHAZADO"))
                .andExpect(flash().attribute("mensaje", "Comentario aprobado: ya es visible para todos."));
        assertThat(comentarioRepository.findById(id).orElseThrow().getEstado()).isEqualTo(EstadoComentario.PUBLICADO);

        mockMvc.perform(post(RUTA + "/" + id + "/eliminar").with(ADMIN).with(csrf()).param("estado", "malicioso"))
                .andExpect(redirectedUrl(RUTA + "?estado=PENDIENTE"))
                .andExpect(flash().attribute("mensaje", "Comentario eliminado."));
        assertThat(comentarioRepository.findById(id)).isEmpty();
    }

    @Test
    void motivoDeRechazoDemasiadoLargoMuestraError() throws Exception {
        Long id = comentarioEnRevision("eres un estupido");
        mockMvc.perform(post(RUTA + "/" + id + "/rechazar").with(ADMIN).with(csrf()).param("motivo", "x".repeat(201)))
                .andExpect(redirectedUrl(RUTA + "?estado=PENDIENTE"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void accionesSinCsrfOSinRolSonRechazadas() throws Exception {
        Long id = comentarioEnRevision("tarado");
        mockMvc.perform(post(RUTA + "/" + id + "/aprobar").with(ADMIN)).andExpect(status().isForbidden());
        mockMvc.perform(post(RUTA + "/" + id + "/aprobar").with(user("user").roles("USER")).with(csrf()))
                .andExpect(status().isForbidden());
        assertThat(comentarioRepository.findById(id).orElseThrow().getEstado()).isEqualTo(EstadoComentario.PENDIENTE);
    }

    @Test
    void comentarioInexistenteDevuelve404() throws Exception {
        mockMvc.perform(post(RUTA + "/999999/aprobar").with(ADMIN).with(csrf())).andExpect(status().isNotFound());
    }
}
