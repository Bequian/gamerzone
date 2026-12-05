package com.bequian.gamerzone.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.api.dto.ComentarioRequest;
import com.bequian.gamerzone.api.dto.ComentariosResponse;
import com.bequian.gamerzone.model.MotivoDenuncia;
import com.bequian.gamerzone.model.Usuario;
import com.bequian.gamerzone.repository.UsuarioRepository;

@SpringBootTest
class ComentarioServiceTest {

    @Autowired
    private ComentarioService servicio;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private String nuevoUsuario() {
        return usuarioRepository.save(new Usuario(DatosPrueba.correoUnico("denuncia"), "hash", "Gamer",
                Set.of("USER"))).getUsername();
    }

    private long nuevoEvento() {
        return eventoService.crear(DatosPrueba.eventoRequest("Evento servicio comentarios")).getId();
    }

    @Test
    void calculaElPromedioYMarcaLosComentariosPropios() {
        long id = nuevoEvento();
        assertThat(servicio.listar(id, "user").promedio()).isNull();

        assertThat(servicio.guardar(id, "user", new ComentarioRequest("  Bueno  ", 4)).creado()).isTrue();
        servicio.guardar(id, "organizador", new ComentarioRequest("Regular", 3));

        ComentariosResponse r = servicio.listar(id, "user");
        assertThat(r.total()).isEqualTo(2);
        assertThat(r.promedio()).isEqualTo(3.5);
        assertThat(r.comentarios()).filteredOn(c -> c.propio()).singleElement()
                .satisfies(c -> assertThat(c.texto()).isEqualTo("Bueno"));   // se guarda sin espacios
        // Se muestra el nombre del autor, nunca su correo/usuario
        assertThat(r.comentarios()).extracting(c -> c.autor()).doesNotContain("user", "organizador");
    }

    @Test
    void soloElAutorOUnAdminPuedenEliminar() {
        long id = nuevoEvento();
        Long comentarioId = servicio.guardar(id, "user", new ComentarioRequest("Hola", 5)).comentario().id();

        assertThatThrownBy(() -> servicio.eliminar(id, comentarioId, "organizador", false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("propios");
        servicio.eliminar(id, comentarioId, "admin", true);
        assertThat(servicio.listar(id, "user").total()).isZero();
    }

    @Test
    void eventoComentarioOUsuarioInexistentesSeRechazan() {
        long id = nuevoEvento();
        assertThatThrownBy(() -> servicio.listar(999999L, "user")).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> servicio.eliminar(id, 999999L, "admin", true))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> servicio.guardar(id, "fantasma", new ComentarioRequest("Hola", 5)))
                .isInstanceOf(ResponseStatusException.class);
    }

    // ===== Moderación: filtro automático =====

    @Test
    void comentarioOfensivoQuedaEnRevisionYSoloLoVeSuAutor() {
        long id = nuevoEvento();
        servicio.guardar(id, "organizador", new ComentarioRequest("Muy buen evento", 4));

        ComentarioService.Guardado guardado = servicio.guardar(id, "user", new ComentarioRequest("Organizador idiota", 1));

        assertThat(guardado.creado()).isTrue();
        assertThat(guardado.publicado()).isFalse();
        assertThat(guardado.comentario().estado()).isEqualTo("PENDIENTE");
        assertThat(guardado.comentario().motivo()).isEqualTo(FiltroContenido.MOTIVO_OFENSIVO);

        // Para otro usuario el comentario no existe y no afecta el promedio
        ComentariosResponse publico = servicio.listar(id, "organizador");
        assertThat(publico.total()).isEqualTo(1);
        assertThat(publico.promedio()).isEqualTo(4.0);
        assertThat(publico.comentarios()).extracting(c -> c.texto()).doesNotContain("Organizador idiota");

        // Su autor sí lo ve, marcado como en revisión
        assertThat(servicio.listar(id, "user").comentarios()).filteredOn(c -> c.propio()).singleElement()
                .satisfies(c -> assertThat(c.estado()).isEqualTo("PENDIENTE"));
    }

    @Test
    void editarUnComentarioEnRevisionNoLoPublicaAutomaticamente() {
        long id = nuevoEvento();
        servicio.guardar(id, "user", new ComentarioRequest("visiten www.estafa.com", 5));

        ComentarioService.Guardado editado = servicio.guardar(id, "user", new ComentarioRequest("Buen evento", 5));

        assertThat(editado.creado()).isFalse();
        assertThat(editado.comentario().estado()).isEqualTo("PENDIENTE");
        assertThat(editado.comentario().motivo()).isEqualTo(ComentarioService.MOTIVO_EDICION);
    }

    @Test
    void editarUnComentarioPublicadoConTextoOfensivoLoEnviaARevision() {
        long id = nuevoEvento();
        servicio.guardar(id, "user", new ComentarioRequest("Buen evento", 5));

        ComentarioService.Guardado editado = servicio.guardar(id, "user", new ComentarioRequest("evento estupido", 1));

        assertThat(editado.publicado()).isFalse();
        assertThat(editado.comentario().motivo()).isEqualTo(FiltroContenido.MOTIVO_OFENSIVO);
    }

    // ===== Moderación: denuncias de la comunidad =====

    @Test
    void conTresDenunciasElComentarioSeOculta() {
        long id = nuevoEvento();
        Long comentarioId = servicio.guardar(id, "organizador", new ComentarioRequest("Comentario polémico", 2))
                .comentario().id();
        String primero = nuevoUsuario();

        assertThat(servicio.denunciar(id, comentarioId, primero, MotivoDenuncia.OFENSIVO)).isFalse();
        assertThat(servicio.listar(id, primero).comentarios()).filteredOn(c -> c.id().equals(comentarioId))
                .singleElement().satisfies(c -> assertThat(c.denunciadoPorMi()).isTrue());
        assertThat(servicio.denunciar(id, comentarioId, nuevoUsuario(), MotivoDenuncia.SPAM)).isFalse();
        assertThat(servicio.denunciar(id, comentarioId, nuevoUsuario(), MotivoDenuncia.OFENSIVO)).isTrue();

        assertThat(servicio.listar(id, "user").total()).isZero();
        assertThat(servicio.listar(id, "organizador").comentarios()).singleElement()
                .satisfies(c -> assertThat(c.motivo()).isEqualTo(ComentarioService.MOTIVO_DENUNCIAS));
    }

    @Test
    void noSePuedeDenunciarDosVecesNiElPropioComentario() {
        long id = nuevoEvento();
        Long comentarioId = servicio.guardar(id, "organizador", new ComentarioRequest("Hola", 4)).comentario().id();
        servicio.denunciar(id, comentarioId, "user", MotivoDenuncia.OTRO);

        assertThatThrownBy(() -> servicio.denunciar(id, comentarioId, "user", MotivoDenuncia.OTRO))
                .isInstanceOf(ValidacionException.class).hasMessage("Ya denunciaste este comentario");
        assertThatThrownBy(() -> servicio.denunciar(id, comentarioId, "organizador", MotivoDenuncia.OTRO))
                .isInstanceOf(ValidacionException.class).hasMessage("No puedes denunciar tu propio comentario");
        assertThatThrownBy(() -> servicio.denunciar(id, 999999L, "user", MotivoDenuncia.OTRO))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void noSePuedeDenunciarUnComentarioQueNoEstaPublicado() {
        long id = nuevoEvento();
        Long comentarioId = servicio.guardar(id, "organizador", new ComentarioRequest("eres un imbecil", 1))
                .comentario().id();
        assertThatThrownBy(() -> servicio.denunciar(id, comentarioId, "user", MotivoDenuncia.OFENSIVO))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("Comentario no encontrado");
    }

    @Test
    void listarSinUsuarioMuestraSoloPublicados() {
        long id = nuevoEvento();
        servicio.guardar(id, "user", new ComentarioRequest("Genial", 5));
        assertThat(servicio.listar(id, null).comentarios()).singleElement()
                .satisfies(c -> assertThat(c.propio()).isFalse());
    }
}
