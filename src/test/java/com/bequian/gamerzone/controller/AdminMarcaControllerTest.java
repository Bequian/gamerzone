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

import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.api.dto.MarcaRequest;
import com.bequian.gamerzone.model.EstadoMarca;
import com.bequian.gamerzone.repository.MarcaRepository;
import com.bequian.gamerzone.service.GestionUsuarioService;
import com.bequian.gamerzone.service.MarcaService;

/** [Privada - ADMIN] Revisión web de la publicidad de las empresas. */
@SpringBootTest
@AutoConfigureMockMvc
class AdminMarcaControllerTest {

    private static final String RUTA = "/admin/marcas";
    private static final RequestPostProcessor ADMIN = user("admin").roles("USER", "ADMIN");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GestionUsuarioService gestionUsuarioService;

    @Autowired
    private MarcaService marcaService;

    @Autowired
    private MarcaRepository marcaRepository;

    private Long marcaPendiente(String nombre, String mensaje) {
        String correo = DatosPrueba.correoUnico("empresa-admin");
        gestionUsuarioService.crear("Empresa Admin", correo, DatosPrueba.PASSWORD_VALIDA, List.of("EMPRESA"));
        return marcaService.crear(correo, new MarcaRequest(nombre, "Rubro", mensaje, "Oferta", List.of("INICIO"),
                List.of())).getId();
    }

    @Test
    void soloAdminPuedeEntrar() throws Exception {
        mockMvc.perform(get(RUTA)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get(RUTA).with(user("empresa").roles("USER", "EMPRESA"))).andExpect(status().isForbidden());
    }

    @Test
    void muestraLasPendientesConLasAlertasDelFiltro() throws Exception {
        marcaPendiente("Marca Sospechosa", "Visita http://ofertas-falsas.com");

        mockMvc.perform(get(RUTA).with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/marcas"))
                .andExpect(model().attribute("filtro", "PENDIENTE"))
                .andExpect(content().string(Matchers.containsString("Marca Sospechosa")))
                .andExpect(content().string(Matchers.containsString("Filtro automático")));

        mockMvc.perform(get(RUTA).param("estado", "<script>").with(ADMIN))
                .andExpect(model().attribute("filtro", "PENDIENTE"));
        mockMvc.perform(get(RUTA).param("estado", "TODAS").with(ADMIN))
                .andExpect(model().attribute("filtro", "TODAS"));
    }

    @Test
    void aprobarRechazarYEliminar() throws Exception {
        Long id = marcaPendiente("Marca Revisada", "Mensaje correcto");

        mockMvc.perform(post(RUTA + "/" + id + "/aprobar").param("estado", "PENDIENTE").with(ADMIN).with(csrf()))
                .andExpect(redirectedUrl(RUTA + "?estado=PENDIENTE"))
                .andExpect(flash().attribute("mensaje", Matchers.containsString("aprobada")));
        assertThat(marcaRepository.findById(id).orElseThrow().getEstado()).isEqualTo(EstadoMarca.APROBADA);

        mockMvc.perform(post(RUTA + "/" + id + "/rechazar").param("motivo", "Engañosa").param("estado", "APROBADA")
                        .with(ADMIN).with(csrf()))
                .andExpect(redirectedUrl(RUTA + "?estado=APROBADA"));
        assertThat(marcaRepository.findById(id).orElseThrow().getMotivoRechazo()).isEqualTo("Engañosa");

        mockMvc.perform(post(RUTA + "/" + id + "/rechazar").param("motivo", "x".repeat(201)).with(ADMIN).with(csrf()))
                .andExpect(redirectedUrl(RUTA + "?estado=PENDIENTE"))
                .andExpect(flash().attribute("error", "El motivo no puede superar los 200 caracteres"));

        mockMvc.perform(get(RUTA).param("estado", "RECHAZADA").with(ADMIN))
                .andExpect(content().string(Matchers.containsString("Motivo del rechazo: Engañosa")));

        mockMvc.perform(post(RUTA + "/" + id + "/eliminar").param("estado", "nada").with(ADMIN).with(csrf()))
                .andExpect(redirectedUrl(RUTA + "?estado=PENDIENTE"));
        assertThat(marcaRepository.findById(id)).isEmpty();
    }

    @Test
    void lasAccionesExigenCsrf() throws Exception {
        Long id = marcaPendiente("Marca CSRF", "Mensaje");
        mockMvc.perform(post(RUTA + "/" + id + "/aprobar").with(ADMIN)).andExpect(status().isForbidden());
    }
}
