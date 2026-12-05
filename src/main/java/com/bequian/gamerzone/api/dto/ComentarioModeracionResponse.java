package com.bequian.gamerzone.api.dto;

import java.time.LocalDateTime;
import java.util.Map;

import com.bequian.gamerzone.model.Comentario;

// Vista del comentario para el moderador (ADMIN): incluye evento, cuenta del autor, estado y denuncias
public record ComentarioModeracionResponse(Long id, Long eventoId, String evento, String autor, String usuario,
                                           String texto, int valoracion, LocalDateTime fecha, String estado,
                                           String motivo, long denuncias, Map<String, Long> motivosDenuncia) {

    public static ComentarioModeracionResponse desde(Comentario c, Map<String, Long> motivosDenuncia) {
        long total = motivosDenuncia.values().stream().mapToLong(Long::longValue).sum();
        return new ComentarioModeracionResponse(c.getId(), c.getEvento().getId(), c.getEvento().getTitulo(),
                c.getUsuario().getNombre(), c.getUsuario().getUsername(), c.getTexto(), c.getValoracion(),
                c.getFecha(), c.getEstado().name(), c.getMotivoModeracion(), total, motivosDenuncia);
    }
}
