package com.bequian.gamerzone.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.web.servlet.MockMvc;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.repository.UsuarioRepository;
import com.bequian.gamerzone.security.JwtService;
import com.bequian.gamerzone.service.GestionUsuarioService;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private GestionUsuarioService gestionUsuarioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private static String tokenDe(String json) {
        return "Bearer " + JsonPath.read(json, "$.token");
    }

    private String nuevoUsuario() throws Exception {
        String correo = DatosPrueba.correoUnico("sesiones");
        gestionUsuarioService.crear("Sesiones", correo, DatosPrueba.PASSWORD_VALIDA, List.of());
        return correo;
    }

    @Test
    void loginCorrectoDevuelveTokenBearerYRoles() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.roles").value(Matchers.hasItem("ROLE_ADMIN")));
    }

    @Test
    void loginIncorrectoDevuelve401ConMensajeGenerico() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void loginSinDatosDevuelve400() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.username").exists());
    }

    @Test
    void renovarEntregaUnTokenNuevoYElAnteriorDejaDeFuncionar() throws Exception {
        String viejo = DatosPrueba.bearer(mockMvc, "user", "test-user");

        String json = mockMvc.perform(post("/api/auth/renovar").header("Authorization", viejo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(3600))
                .andExpect(jsonPath("$.username").value("user"))
                .andReturn().getResponse().getContentAsString();
        String nuevo = tokenDe(json);

        mockMvc.perform(get("/api/eventos/1").header("Authorization", nuevo)).andExpect(status().isOk());
        mockMvc.perform(get("/api/eventos/1").header("Authorization", viejo)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/renovar").header("Authorization", viejo)).andExpect(status().isUnauthorized());
    }

    @Test
    void renovarSinTokenOConLaSesionVencidaDevuelve401() throws Exception {
        mockMvc.perform(post("/api/auth/renovar")).andExpect(status().isUnauthorized());

        // Token vigente, pero de una sesión iniciada hace más de 8 horas (máximo permitido)
        int version = usuarioRepository.findByUsername("user").orElseThrow().getVersionToken();
        String antiguo = jwtService.generarToken(User.withUsername("user").password("x").roles("USER").build(),
                version, Instant.now().minus(9, ChronoUnit.HOURS));
        mockMvc.perform(post("/api/auth/renovar").header("Authorization", "Bearer " + antiguo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value(Matchers.containsString("inicia sesión nuevamente")));
    }

    @Test
    void logoutRevocaSoloElTokenUsado() throws Exception {
        String correo = nuevoUsuario();
        String uno = DatosPrueba.bearer(mockMvc, correo, DatosPrueba.PASSWORD_VALIDA);
        String dos = DatosPrueba.bearer(mockMvc, correo, DatosPrueba.PASSWORD_VALIDA);

        mockMvc.perform(post("/api/auth/logout").header("Authorization", uno)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/eventos/1").header("Authorization", uno)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/eventos/1").header("Authorization", dos)).andExpect(status().isOk());
    }

    @Test
    void logoutTodasInvalidaTodosLosTokensDelUsuario() throws Exception {
        String correo = nuevoUsuario();
        String uno = DatosPrueba.bearer(mockMvc, correo, DatosPrueba.PASSWORD_VALIDA);
        String dos = DatosPrueba.bearer(mockMvc, correo, DatosPrueba.PASSWORD_VALIDA);

        mockMvc.perform(post("/api/auth/logout-todas").header("Authorization", uno)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/eventos/1").header("Authorization", uno)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/eventos/1").header("Authorization", dos)).andExpect(status().isUnauthorized());
        // Un login nuevo sí funciona
        mockMvc.perform(get("/api/eventos/1")
                        .header("Authorization", DatosPrueba.bearer(mockMvc, correo, DatosPrueba.PASSWORD_VALIDA)))
                .andExpect(status().isOk());
    }

    @Test
    void cambiarLaContrasenaInvalidaLosTokensEmitidos() throws Exception {
        String correo = nuevoUsuario();
        String token = DatosPrueba.bearer(mockMvc, correo, DatosPrueba.PASSWORD_VALIDA);
        Long id = usuarioRepository.findByUsername(correo).orElseThrow().getId();

        gestionUsuarioService.actualizar(id, "Sesiones", List.of(), "OtraClave99", "admin");

        mockMvc.perform(get("/api/eventos/1").header("Authorization", token)).andExpect(status().isUnauthorized());
    }
}
