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
import com.bequian.gamerzone.model.Marca;
import com.bequian.gamerzone.repository.MarcaRepository;
import com.bequian.gamerzone.service.EventoService;
import com.bequian.gamerzone.service.GestionUsuarioService;
import com.bequian.gamerzone.service.MarcaService;

/**
 * [Privada - EMPRESA] Gestión web de las marcas: solo EMPRESA, CSRF obligatorio y cada empresa
 * solo puede ver y modificar sus propias marcas.
 */
@SpringBootTest
@AutoConfigureMockMvc
class EmpresaMarcaControllerTest {

    private static final String RUTA = "/empresa/marcas";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GestionUsuarioService gestionUsuarioService;

    @Autowired
    private MarcaService marcaService;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private EventoService eventoService;

    private String nuevaEmpresa() {
        String correo = DatosPrueba.correoUnico("empresa-web");
        gestionUsuarioService.crear("Empresa Web", correo, DatosPrueba.PASSWORD_VALIDA, List.of("EMPRESA"));
        return correo;
    }

    private static RequestPostProcessor como(String correo) {
        return user(correo).roles("USER", "EMPRESA");
    }

    private Marca marcaDe(String correo, String nombre) {
        return marcaService.crear(correo, new MarcaRequest(nombre, "Rubro", "Mensaje", null, List.of("INICIO"), List.of()));
    }

    @Test
    void soloLasEmpresasEntran() throws Exception {
        mockMvc.perform(get(RUTA)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get(RUTA).with(user("user").roles("USER"))).andExpect(status().isForbidden());
        mockMvc.perform(get(RUTA).with(user("admin").roles("USER", "ADMIN"))).andExpect(status().isForbidden());
    }

    @Test
    void listaSoloLasMarcasPropias() throws Exception {
        String empresa = nuevaEmpresa();
        String otra = nuevaEmpresa();
        marcaDe(empresa, "Marca Propia");
        marcaDe(otra, "Marca Ajena");

        mockMvc.perform(get(RUTA).with(como(empresa)))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa/marcas"))
                .andExpect(model().attribute("marcas", Matchers.hasSize(1)))
                .andExpect(content().string(Matchers.containsString("Marca Propia")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Marca Ajena"))))
                .andExpect(content().string(Matchers.containsString("En revisión")));
    }

    @Test
    void crearUnaMarcaLaDejaEnRevision() throws Exception {
        String empresa = nuevaEmpresa();
        long evento = eventoService.crear(DatosPrueba.eventoRequest("Evento con marca web")).getId();

        mockMvc.perform(get(RUTA + "/nueva").with(como(empresa)))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa/marca-form"))
                .andExpect(content().string(Matchers.containsString("Evento con marca web")));

        mockMvc.perform(post(RUTA + "/nueva").with(como(empresa)).with(csrf())
                        .param("nombre", "GZ Energy").param("rubro", "Bebidas").param("mensaje", "Energía para jugar")
                        .param("oferta", "2x1").param("secciones", "INICIO", "DETALLE_EVENTO")
                        .param("eventos", String.valueOf(evento)))
                .andExpect(redirectedUrl(RUTA))
                .andExpect(flash().attribute("mensaje", Matchers.containsString("revisión")));

        Marca creada = marcaService.deEmpresa(empresa).get(0);
        assertThat(creada.getEstado()).isEqualTo(EstadoMarca.PENDIENTE);
        assertThat(creada.presenteEn(evento)).isTrue();
    }

    @Test
    void datosInvalidosVuelvenAlFormularioConElError() throws Exception {
        String empresa = nuevaEmpresa();
        mockMvc.perform(post(RUTA + "/nueva").with(como(empresa)).with(csrf())
                        .param("nombre", "Sin secciones").param("rubro", "R").param("mensaje", "M"))
                .andExpect(status().isOk())
                .andExpect(view().name("empresa/marca-form"))
                .andExpect(model().attribute("error", "Elige al menos una sección donde mostrar la publicidad"));

        Marca marca = marcaDe(empresa, "Editable");
        mockMvc.perform(post(RUTA + "/" + marca.getId() + "/editar").with(como(empresa)).with(csrf())
                        .param("nombre", "").param("rubro", "R").param("mensaje", "M").param("secciones", "INICIO"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("marcaId", marca.getId()))
                .andExpect(model().attribute("error", "El nombre de la marca es obligatorio"));
    }

    @Test
    void editarYEliminarUnaMarcaPropia() throws Exception {
        String empresa = nuevaEmpresa();
        Marca marca = marcaDe(empresa, "Antes");
        marcaService.aprobar(marca.getId());

        mockMvc.perform(get(RUTA + "/" + marca.getId() + "/editar").with(como(empresa)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("marcaId", marca.getId()));

        mockMvc.perform(post(RUTA + "/" + marca.getId() + "/editar").with(como(empresa)).with(csrf())
                        .param("nombre", "Después").param("rubro", "R").param("mensaje", "M").param("secciones", "EVENTOS"))
                .andExpect(redirectedUrl(RUTA))
                .andExpect(flash().attribute("mensaje", Matchers.containsString("revisión")));
        Marca editada = marcaRepository.findById(marca.getId()).orElseThrow();
        assertThat(editada.getNombre()).isEqualTo("Después");
        assertThat(editada.getEstado()).isEqualTo(EstadoMarca.PENDIENTE);

        mockMvc.perform(post(RUTA + "/" + marca.getId() + "/eliminar").with(como(empresa)).with(csrf()))
                .andExpect(redirectedUrl(RUTA));
        assertThat(marcaRepository.findById(marca.getId())).isEmpty();
    }

    @Test
    void noSePuedeTocarLaMarcaDeOtraEmpresaNiSinCsrf() throws Exception {
        String empresa = nuevaEmpresa();
        String intrusa = nuevaEmpresa();
        Marca marca = marcaDe(empresa, "Protegida");

        mockMvc.perform(get(RUTA + "/" + marca.getId() + "/editar").with(como(intrusa)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(RUTA + "/" + marca.getId() + "/eliminar").with(como(intrusa)).with(csrf()))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(RUTA + "/" + marca.getId() + "/eliminar").with(como(empresa)))
                .andExpect(status().isForbidden());
        assertThat(marcaRepository.findById(marca.getId())).isPresent();
    }

    @Test
    void alLlegarAlMaximoNoSeMuestraElBotonDeNuevaMarca() throws Exception {
        String empresa = nuevaEmpresa();
        for (int i = 0; i < MarcaService.MAX_MARCAS_POR_EMPRESA; i++) {
            marcaDe(empresa, "Marca " + i);
        }
        mockMvc.perform(get(RUTA).with(como(empresa)))
                .andExpect(content().string(Matchers.containsString("Alcanzaste el máximo")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("+ Nueva marca"))));
    }
}
