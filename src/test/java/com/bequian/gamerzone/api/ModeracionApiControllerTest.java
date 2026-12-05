package com.bequian.gamerzone.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.service.EventoService;

/**
 * [Privada - ADMIN] API de moderación de comentarios, probada con tokens JWT reales:
 * un usuario comenta algo ofensivo por la API, queda en revisión y el administrador lo gestiona.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ModeracionApiControllerTest {

    private static final String RUTA = "/api/admin/comentarios";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventoService eventoService;

    private String admin() throws Exception {
        return DatosPrueba.bearer(mockMvc, "admin", "test-admin");
    }

    private long comentarioOfensivoPorApi() throws Exception {
        long evento = eventoService.crear(DatosPrueba.eventoRequest("Evento moderación API")).getId();
        String json = mockMvc.perform(post("/api/eventos/" + evento + "/comentarios")
                        .header("Authorization", DatosPrueba.bearer(mockMvc, "user", "test-user"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"Pésimo, el organizador es un imbécil\",\"valoracion\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andReturn().getResponse().getContentAsString();
        return DatosPrueba.idDe(json);
    }

    @Test
    void sinTokenOSinRolAdminSeRechaza() throws Exception {
        mockMvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(RUTA).header("Authorization", DatosPrueba.bearer(mockMvc, "user", "test-user")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(RUTA).header("Authorization", DatosPrueba.bearer(mockMvc, "organizador", "test-org")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminListaRevisaYApruebaUnComentario() throws Exception {
        long id = comentarioOfensivoPorApi();
        String token = admin();

        mockMvc.perform(get(RUTA).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(Matchers.hasItem((int) id)))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].motivo").value(Matchers.hasItem(
                        "Posible lenguaje ofensivo o discriminatorio")));

        mockMvc.perform(get(RUTA + "/resumen").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PENDIENTE").isNumber());

        mockMvc.perform(put(RUTA + "/" + id + "/aprobar").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PUBLICADO"));
    }

    @Test
    void adminRechazaConMotivoYLuegoElimina() throws Exception {
        long id = comentarioOfensivoPorApi();
        String token = admin();

        mockMvc.perform(put(RUTA + "/" + id + "/rechazar").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Insultos\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"))
                .andExpect(jsonPath("$.motivo").value("Insultos"));

        mockMvc.perform(put(RUTA + "/" + id + "/rechazar").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("No cumple las normas de la comunidad"));

        mockMvc.perform(delete(RUTA + "/" + id).header("Authorization", token))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete(RUTA + "/" + id).header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void validacionesDeLaApi() throws Exception {
        String token = admin();
        mockMvc.perform(get(RUTA).param("estado", "BORRADOS").header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Filtro no válido"));
        mockMvc.perform(put(RUTA + "/1/rechazar").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"" + "x".repeat(201) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.motivo").exists());
        mockMvc.perform(put(RUTA + "/999999/aprobar").header("Authorization", token))
                .andExpect(status().isNotFound());
    }
}
