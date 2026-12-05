package com.bequian.gamerzone.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.model.Comentario;
import com.bequian.gamerzone.model.DenunciaComentario;
import com.bequian.gamerzone.model.EstadoComentario;
import com.bequian.gamerzone.model.Evento;
import com.bequian.gamerzone.model.MotivoDenuncia;
import com.bequian.gamerzone.model.Usuario;
import com.bequian.gamerzone.service.EventoService;

// @Transactional: cada test se revierte al terminar
@SpringBootTest
@Transactional
class DenunciaComentarioRepositoryTest {

    @Autowired
    private DenunciaComentarioRepository repository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EventoService eventoService;

    @Test
    void registraCuentaYAgrupaDenuncias() {
        Evento evento = eventoService.crear(DatosPrueba.eventoRequest("Evento repo denuncias"));
        Usuario autor = usuarioRepository.findByUsername("organizador").orElseThrow();
        Usuario user = usuarioRepository.findByUsername("user").orElseThrow();
        Usuario admin = usuarioRepository.findByUsername("admin").orElseThrow();
        Comentario comentario = comentarioRepository.save(new Comentario(evento, autor, "Comentario", 1));
        long denunciadosAntes = repository.contarPublicadosDenunciados();

        repository.save(new DenunciaComentario(comentario, user, MotivoDenuncia.OFENSIVO));
        repository.save(new DenunciaComentario(comentario, admin, MotivoDenuncia.OFENSIVO));

        assertThat(repository.existsByComentarioIdAndUsuarioUsername(comentario.getId(), "user")).isTrue();
        assertThat(repository.existsByComentarioIdAndUsuarioUsername(comentario.getId(), "organizador")).isFalse();
        assertThat(repository.countByComentarioId(comentario.getId())).isEqualTo(2);
        assertThat(repository.findComentariosDenunciadosPor(evento.getId(), "user")).containsExactly(comentario.getId());
        assertThat(repository.contarPublicadosDenunciados()).isEqualTo(denunciadosAntes + 1);

        List<Object[]> grupos = repository.contarPorComentarioYMotivo();
        assertThat(grupos).anySatisfy(fila -> {
            assertThat(fila[0]).isEqualTo(comentario.getId());
            assertThat(fila[1]).isEqualTo(MotivoDenuncia.OFENSIVO);
            assertThat(fila[2]).isEqualTo(2L);
        });

        repository.deleteByComentario(comentario.getId());
        assertThat(repository.countByComentarioId(comentario.getId())).isZero();
    }

    @Test
    void consultasDeModeracionDelRepositorioDeComentarios() {
        Evento evento = eventoService.crear(DatosPrueba.eventoRequest("Evento repo moderación"));
        Usuario autor = usuarioRepository.findByUsername("organizador").orElseThrow();
        Comentario pendiente = new Comentario(evento, autor, "Texto en revisión", 2);
        pendiente.enviarARevision("Posible lenguaje ofensivo");
        comentarioRepository.save(pendiente);
        long pendientesAntes = comentarioRepository.countByEstado(EstadoComentario.PENDIENTE);

        assertThat(comentarioRepository.findParaModeracion(EstadoComentario.PENDIENTE)).contains(pendiente);
        assertThat(comentarioRepository.findTodosParaModeracion()).contains(pendiente);
        assertThat(comentarioRepository.findPublicadosDenunciados()).doesNotContain(pendiente);
        assertThat(pendientesAntes).isPositive();
    }
}
