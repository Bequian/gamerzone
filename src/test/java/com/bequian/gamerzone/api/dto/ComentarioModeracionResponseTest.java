package com.bequian.gamerzone.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.bequian.gamerzone.model.Comentario;
import com.bequian.gamerzone.model.Evento;
import com.bequian.gamerzone.model.ServiciosEvento;
import com.bequian.gamerzone.model.Usuario;

class ComentarioModeracionResponseTest {

    @Test
    void desdeIncluyeEventoAutorEstadoYDenuncias() {
        Evento evento = new Evento("LAN Party", "LAN Party", "Descripción", LocalDate.of(2030, 1, 1),
                LocalTime.NOON, "Santiago", "Calle 1", List.of("GamerZone"),
                new ServiciosEvento(true, true, false, false), List.of(), false);
        Usuario autor = new Usuario("ana@test.cl", "hash", "Ana", Set.of("USER"));
        Comentario comentario = new Comentario(evento, autor, "Texto dudoso", 2);
        comentario.enviarARevision("Ocultado por denuncias de la comunidad");

        ComentarioModeracionResponse r = ComentarioModeracionResponse.desde(comentario,
                Map.of("OFENSIVO", 2L, "SPAM", 1L));

        assertThat(r.evento()).isEqualTo("LAN Party");
        assertThat(r.autor()).isEqualTo("Ana");
        assertThat(r.usuario()).isEqualTo("ana@test.cl");
        assertThat(r.texto()).isEqualTo("Texto dudoso");
        assertThat(r.valoracion()).isEqualTo(2);
        assertThat(r.estado()).isEqualTo("PENDIENTE");
        assertThat(r.motivo()).contains("denuncias");
        assertThat(r.denuncias()).isEqualTo(3);
        assertThat(r.motivosDenuncia()).containsEntry("OFENSIVO", 2L);
    }

    @Test
    void sinDenunciasElTotalEsCero() {
        Evento evento = new Evento("E", "Torneo", "D", LocalDate.of(2030, 1, 1), LocalTime.NOON, "Santiago",
                "Calle", List.of("GZ"), new ServiciosEvento(false, false, false, false), List.of(), false);
        Comentario comentario = new Comentario(evento, new Usuario("u@test.cl", "h", "U", Set.of("USER")), "Bien", 5);
        assertThat(ComentarioModeracionResponse.desde(comentario, Map.of()).denuncias()).isZero();
    }
}
