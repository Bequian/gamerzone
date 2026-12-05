package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class DenunciaComentarioTest {

    @Test
    void guardaComentarioUsuarioMotivoYFecha() {
        Evento evento = new Evento("LAN", "LAN Party", "Descripción", LocalDate.of(2030, 1, 1), LocalTime.NOON,
                "Santiago", "Calle 1", List.of("GamerZone"), new ServiciosEvento(true, true, false, false),
                List.of(), false);
        Usuario autor = new Usuario("autor@test.cl", "hash", "Autor", Set.of("USER"));
        Usuario denunciante = new Usuario("denuncia@test.cl", "hash", "Denunciante", Set.of("USER"));
        Comentario comentario = new Comentario(evento, autor, "Texto", 1);

        DenunciaComentario denuncia = new DenunciaComentario(comentario, denunciante, MotivoDenuncia.OFENSIVO);

        assertThat(denuncia.getComentario()).isSameAs(comentario);
        assertThat(denuncia.getUsuario()).isSameAs(denunciante);
        assertThat(denuncia.getMotivo()).isEqualTo(MotivoDenuncia.OFENSIVO);
        assertThat(denuncia.getFecha()).isNotNull();
        assertThat(denuncia.getId()).isNull();
    }
}
