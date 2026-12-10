package com.bequian.gamerzone.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.api.dto.ComentarioModeracionResponse;
import com.bequian.gamerzone.api.dto.ComentarioRequest;
import com.bequian.gamerzone.model.MotivoDenuncia;
import com.bequian.gamerzone.model.Usuario;
import com.bequian.gamerzone.repository.DenunciaComentarioRepository;
import com.bequian.gamerzone.repository.UsuarioRepository;

@SpringBootTest
class ModeracionServiceTest {

    @Autowired
    private ModeracionService moderacion;

    @Autowired
    private ComentarioService comentarioService;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private DenunciaComentarioRepository denunciaRepository;

    private long nuevoEvento() {
        return eventoService.crear(DatosPrueba.eventoRequest("Evento moderación")).getId();
    }

    private Long comentar(long eventoId, String usuario, String texto) {
        return comentarioService.guardar(eventoId, usuario, new ComentarioRequest(texto, 3)).comentario().id();
    }

    private String nuevoUsuario() {
        return usuarioRepository.save(new Usuario(DatosPrueba.correoUnico("mod"), "hash", "Gamer",
                Set.of("USER"))).getUsername();
    }

    @Test
    void listaCadaComentarioEnSuPestana() {
        long evento = nuevoEvento();
        Long pendiente = comentar(evento, "user", "organizador idiota");
        Long publicado = comentar(evento, "organizador", "Todo muy bien");
        comentarioService.denunciar(evento, publicado, "user", MotivoDenuncia.SPAM);

        assertThat(moderacion.listar("PENDIENTE")).extracting(ComentarioModeracionResponse::id).contains(pendiente)
                .doesNotContain(publicado);
        assertThat(moderacion.listar(null)).extracting(ComentarioModeracionResponse::id).contains(pendiente);
        assertThat(moderacion.listar("denunciados")).filteredOn(c -> c.id().equals(publicado)).singleElement()
                .satisfies(c -> {
                    assertThat(c.denuncias()).isEqualTo(1);
                    assertThat(c.motivosDenuncia()).containsEntry("SPAM", 1L);
                });
        assertThat(moderacion.listar("PUBLICADO")).extracting(ComentarioModeracionResponse::id).contains(publicado);
        assertThat(moderacion.listar("TODOS")).extracting(ComentarioModeracionResponse::id)
                .contains(pendiente, publicado);
    }

    @Test
    void resumenYComentariosPorRevisar() {
        long evento = nuevoEvento();
        long antes = moderacion.porRevisar();
        comentar(evento, "user", "vendo cuentas robadas");

        assertThat(moderacion.porRevisar()).isEqualTo(antes + 1);
        assertThat(moderacion.resumen()).containsOnlyKeys("PENDIENTE", "DENUNCIADOS", "PUBLICADO", "RECHAZADO");
        assertThat(moderacion.resumen().get("PENDIENTE")).isPositive();
    }

    @Test
    void aprobarPublicaElComentarioYResuelveSusDenuncias() {
        long evento = nuevoEvento();
        Long id = comentar(evento, "organizador", "Comentario correcto");
        comentarioService.denunciar(evento, id, nuevoUsuario(), MotivoDenuncia.OFENSIVO);
        comentarioService.denunciar(evento, id, nuevoUsuario(), MotivoDenuncia.OFENSIVO);
        comentarioService.denunciar(evento, id, nuevoUsuario(), MotivoDenuncia.OFENSIVO);   // queda oculto

        ComentarioModeracionResponse aprobado = moderacion.aprobar(id);

        assertThat(aprobado.estado()).isEqualTo("PUBLICADO");
        assertThat(aprobado.motivo()).isNull();
        assertThat(denunciaRepository.countByComentarioId(id)).isZero();
        assertThat(comentarioService.listar(evento, "user").total()).isEqualTo(1);
    }

    @Test
    void rechazarConMotivoPropioOPorDefecto() {
        long evento = nuevoEvento();
        Long id = comentar(evento, "user", "eres un tarado");

        assertThat(moderacion.rechazar(id, "  Insulta a otros jugadores  ").motivo())
                .isEqualTo("Insulta a otros jugadores");
        assertThat(moderacion.rechazar(id, " ").motivo()).isEqualTo(ModeracionService.MOTIVO_RECHAZO_DEFECTO);
        assertThat(moderacion.rechazar(id, null).estado()).isEqualTo("RECHAZADO");

        // El autor ve su comentario rechazado con el motivo; el resto no lo ve
        assertThat(comentarioService.listar(evento, "user").comentarios()).singleElement()
                .satisfies(c -> assertThat(c.estado()).isEqualTo("RECHAZADO"));
        assertThat(comentarioService.listar(evento, "organizador").comentarios()).isEmpty();
    }

    @Test
    void motivoDemasiadoLargoSeRechaza() {
        long evento = nuevoEvento();
        Long id = comentar(evento, "user", "Hola");
        String largo = "x".repeat(201);
        assertThatThrownBy(() -> moderacion.rechazar(id, largo)).isInstanceOf(ValidacionException.class);
    }

    @Test
    void eliminarBorraElComentarioYSusDenuncias() {
        long evento = nuevoEvento();
        Long id = comentar(evento, "organizador", "Comentario a eliminar");
        comentarioService.denunciar(evento, id, "user", MotivoDenuncia.OTRO);

        moderacion.eliminar(id);

        assertThat(denunciaRepository.countByComentarioId(id)).isZero();   // ON DELETE CASCADE
        assertThatThrownBy(() -> moderacion.aprobar(id)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void filtroNoValidoSeRechaza() {
        assertThat(ModeracionService.normalizarFiltro(" publicado ")).isEqualTo("PUBLICADO");
        // Sin filtro (nulo o en blanco) se muestran los pendientes de revisión
        assertThat(ModeracionService.normalizarFiltro(null)).isEqualTo("PENDIENTE");
        assertThat(ModeracionService.normalizarFiltro("   ")).isEqualTo("PENDIENTE");
        assertThatThrownBy(() -> ModeracionService.normalizarFiltro("BORRADOS"))
                .isInstanceOf(ValidacionException.class).hasMessage("Filtro no válido");
    }
}
