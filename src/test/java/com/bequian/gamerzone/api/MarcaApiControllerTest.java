package com.bequian.gamerzone.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.service.GestionUsuarioService;

/**
 * API de marcas con tokens JWT reales: publicidad pública, CRUD de la EMPRESA sobre sus marcas
 * y revisión del ADMIN.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MarcaApiControllerTest {

    private static final String MARCA_JSON = """
            {"nombre": "%s", "rubro": "Periféricos", "mensaje": "Teclados para competir",
             "oferta": "10%% dcto.", "secciones": ["INICIO", "EVENTOS"], "eventos": []}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GestionUsuarioService gestionUsuarioService;

    private String empresaNueva() throws Exception {
        String correo = DatosPrueba.correoUnico("empresa-api");
        gestionUsuarioService.crear("Empresa API", correo, DatosPrueba.PASSWORD_VALIDA, List.of("EMPRESA"));
        return DatosPrueba.bearer(mockMvc, correo, DatosPrueba.PASSWORD_VALIDA);
    }

    private String admin() throws Exception {
        return DatosPrueba.bearer(mockMvc, "admin", "test-admin");
    }

    private long crear(String token, String nombre) throws Exception {
        String json = mockMvc.perform(post("/api/empresa/marcas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(MARCA_JSON.formatted(nombre)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.empresa").value("Empresa API"))
                .andReturn().getResponse().getContentAsString();
        return DatosPrueba.idDe(json);
    }

    @Test
    void laPublicidadAprobadaEsPublica() throws Exception {
        mockMvc.perform(get("/api/marcas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre").value(Matchers.hasItem("HexaGear")))
                .andExpect(jsonPath("$[*].estado").value(Matchers.everyItem(Matchers.is("APROBADA"))));
        mockMvc.perform(get("/api/marcas").param("seccion", "eventos")).andExpect(status().isOk());
        mockMvc.perform(get("/api/marcas").param("seccion", "ADMIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Sección no válida"));
    }

    @Test
    void soloLasEmpresasGestionanMarcas() throws Exception {
        mockMvc.perform(get("/api/empresa/marcas")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/empresa/marcas")
                        .header("Authorization", DatosPrueba.bearer(mockMvc, "user", "test-user")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/empresa/marcas").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON).content(MARCA_JSON.formatted("X")))
                .andExpect(status().isForbidden());
    }

    @Test
    void crudDeLaEmpresaSobreSusMarcas() throws Exception {
        String empresa = empresaNueva();
        long id = crear(empresa, "Marca API");

        mockMvc.perform(get("/api/empresa/marcas").header("Authorization", empresa))
                .andExpect(jsonPath("$", Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].secciones", Matchers.contains("EVENTOS", "INICIO")));

        mockMvc.perform(put("/api/empresa/marcas/" + id).header("Authorization", empresa)
                        .contentType(MediaType.APPLICATION_JSON).content(MARCA_JSON.formatted("Marca API 2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Marca API 2"));

        mockMvc.perform(post("/api/empresa/marcas").header("Authorization", empresa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"rubro\":\"R\",\"mensaje\":\"M\",\"secciones\":[\"INICIO\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El nombre de la marca es obligatorio"));

        mockMvc.perform(delete("/api/empresa/marcas/" + id).header("Authorization", empresa))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/empresa/marcas").header("Authorization", empresa))
                .andExpect(jsonPath("$", Matchers.hasSize(0)));
    }

    @Test
    void unaEmpresaNoPuedeModificarMarcasDeOtra() throws Exception {
        long id = crear(empresaNueva(), "Marca Protegida");
        String intrusa = empresaNueva();

        mockMvc.perform(put("/api/empresa/marcas/" + id).header("Authorization", intrusa)
                        .contentType(MediaType.APPLICATION_JSON).content(MARCA_JSON.formatted("Robada")))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/empresa/marcas/" + id).header("Authorization", intrusa))
                .andExpect(status().isNotFound());
    }

    @Test
    void elAdminRevisaLasMarcas() throws Exception {
        long id = crear(empresaNueva(), "Marca Para Revisar");
        String admin = admin();

        mockMvc.perform(get("/api/admin/marcas").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre").value(Matchers.hasItem("Marca Para Revisar")));
        mockMvc.perform(get("/api/admin/marcas/resumen").header("Authorization", admin))
                .andExpect(jsonPath("$.PENDIENTE").isNumber());

        mockMvc.perform(put("/api/admin/marcas/" + id + "/aprobar").header("Authorization", admin))
                .andExpect(jsonPath("$.estado").value("APROBADA"));
        mockMvc.perform(get("/api/marcas")).andExpect(jsonPath("$[*].nombre").value(Matchers.hasItem("Marca Para Revisar")));

        mockMvc.perform(put("/api/admin/marcas/" + id + "/rechazar").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Engañosa\"}"))
                .andExpect(jsonPath("$.estado").value("RECHAZADA"))
                .andExpect(jsonPath("$.motivoRechazo").value("Engañosa"));
        mockMvc.perform(put("/api/admin/marcas/" + id + "/rechazar").header("Authorization", admin))
                .andExpect(jsonPath("$.motivoRechazo").value("No cumple las políticas de publicidad"));

        mockMvc.perform(delete("/api/admin/marcas/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/admin/marcas/" + id + "/aprobar").header("Authorization", admin))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/marcas").header("Authorization", empresaNueva()))
                .andExpect(status().isForbidden());
    }
}
