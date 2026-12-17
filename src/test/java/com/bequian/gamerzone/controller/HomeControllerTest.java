package com.bequian.gamerzone.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.bequian.gamerzone.model.EstadoMarca;

@SpringBootTest
@AutoConfigureMockMvc
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void inicioEsPublicoYMuestraEventosYMarcas() throws Exception {
        for (String ruta : new String[] {"/", "/home"}) {
            mockMvc.perform(get(ruta))
                    .andExpect(status().isOk())
                    .andExpect(view().name("home"))
                    .andExpect(model().attribute("marcas", Matchers.hasSize(4)))
                    .andExpect(model().attributeExists("destacados", "proximos"));
        }
    }

    @Test
    void enElInicioSoloAparecenMarcasAprobadasDeEsaSeccion() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(model().attribute("marcas", Matchers.everyItem(
                        Matchers.hasProperty("estado", Matchers.is(EstadoMarca.APROBADA)))))
                .andExpect(model().attribute("marcas", Matchers.hasItem(Matchers.hasProperty("nombre", Matchers.is("NovaNet")))));
    }
}
