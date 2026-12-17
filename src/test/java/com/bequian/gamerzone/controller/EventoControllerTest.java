package com.bequian.gamerzone.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.api.dto.ComentarioRequest;
import com.bequian.gamerzone.api.dto.MarcaRequest;
import com.bequian.gamerzone.service.ComentarioService;
import com.bequian.gamerzone.service.EventoService;
import com.bequian.gamerzone.service.GestionUsuarioService;
import com.bequian.gamerzone.service.MarcaService;

@SpringBootTest
@AutoConfigureMockMvc
class EventoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private ComentarioService comentarioService;

    @Autowired
    private GestionUsuarioService gestionUsuarioService;

    @Autowired
    private MarcaService marcaService;

    @Test
    void busquedaPublicaFiltraPorCategoria() throws Exception {
        mockMvc.perform(get("/eventos").param("categoria", "Torneo"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/lista"))
                .andExpect(model().attribute("categoriaSel", "Torneo"))
                .andExpect(model().attribute("eventos",
                        Matchers.everyItem(Matchers.hasProperty("categoria", Matchers.is("Torneo")))));
    }

    @Test
    void rangoDeFechasInvertidoMuestraError() throws Exception {
        mockMvc.perform(get("/eventos").param("desde", "2030-02-01").param("hasta", "2030-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errorFechas"))
                .andExpect(model().attribute("eventos", List.of()));
    }

    @Test
    void filtrarConUnaFechaOConRangoValidoNoMuestraError() throws Exception {
        // Solo "desde" o solo "hasta": el rango queda abierto y no hay nada que comparar
        mockMvc.perform(get("/eventos").param("desde", "2030-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("errorFechas"));
        mockMvc.perform(get("/eventos").param("hasta", "2030-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("errorFechas"));
        // Rango completo y en orden: tampoco hay error
        mockMvc.perform(get("/eventos").param("desde", "2030-01-01").param("hasta", "2030-12-31"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("errorFechas"));
    }

    @Test
    void detalleRequiereSesionYMuestraElEvento() throws Exception {
        long id = eventoService.crear(DatosPrueba.eventoRequest("Evento detalle web")).getId();

        mockMvc.perform(get("/eventos/" + id)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/eventos/" + id).with(user("user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/detalle"))
                .andExpect(model().attribute("estrellasPromedio", 0))
                .andExpect(model().attributeExists("evento", "comentarios", "fotos", "videos", "compartir"));
    }

    @Test
    void eventoInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/eventos/999999").with(user("user").roles("USER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void detalleMuestraElEstadoDeModeracionAlAutorYElBotonDenunciarAOtros() throws Exception {
        long id = eventoService.crear(DatosPrueba.eventoRequest("Evento detalle moderación")).getId();
        comentarioService.guardar(id, "user", new ComentarioRequest("eres un idiota", 1));
        comentarioService.guardar(id, "organizador",
                new ComentarioRequest("Buen evento", 5));

        mockMvc.perform(get("/eventos/" + id).with(user("user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content()
                        .string(Matchers.allOf(Matchers.containsString("En revisión"),
                                Matchers.containsString("Denunciar"))));
        // Otro usuario no ve el comentario en revisión
        mockMvc.perform(get("/eventos/" + id).with(user("admin").roles("USER", "ADMIN")))
                .andExpect(content()
                        .string(Matchers.not(Matchers.containsString("eres un idiota"))));
    }

    @Test
    void laBusquedaYElDetalleMuestranLaPublicidadAprobada() throws Exception {
        mockMvc.perform(get("/eventos"))
                .andExpect(model().attribute("marcas", Matchers.hasItem(Matchers.hasProperty("nombre", Matchers.is("HexaGear")))))
                .andExpect(content().string(Matchers.containsString("Marcas asociadas")));

        // Marca presente en un evento nuevo, aprobada por el administrador
        long evento = eventoService.crear(DatosPrueba.eventoRequest("Evento con marcas")).getId();
        String correo = DatosPrueba.correoUnico("empresa-detalle");
        gestionUsuarioService.crear("Empresa Detalle", correo, DatosPrueba.PASSWORD_VALIDA, List.of("EMPRESA"));
        Long marca = marcaService.crear(correo, new MarcaRequest("Marca Presente", "Rubro", "Mensaje", "Oferta",
                List.of("EVENTOS"), List.of(evento))).getId();
        marcaService.aprobar(marca);

        mockMvc.perform(get("/eventos/" + evento).with(user("user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Marca Presente")))
                .andExpect(content().string(Matchers.containsString("Presente en el evento")))
                .andExpect(content().string(Matchers.containsString("PixelFuel")));   // publicidad en todos los detalles
    }
}
