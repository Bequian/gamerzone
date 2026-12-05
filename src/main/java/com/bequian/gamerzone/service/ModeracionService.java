package com.bequian.gamerzone.service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bequian.gamerzone.api.dto.ComentarioModeracionResponse;
import com.bequian.gamerzone.model.Comentario;
import com.bequian.gamerzone.model.EstadoComentario;
import com.bequian.gamerzone.repository.ComentarioRepository;
import com.bequian.gamerzone.repository.DenunciaComentarioRepository;

/**
 * [Privada - ADMIN] Gestión de la publicación de comentarios: el moderador revisa los comentarios
 * retenidos por el filtro automático o denunciados por la comunidad y decide si se publican o no.
 */
@Service
public class ModeracionService {

    // Filtros del panel (lista blanca: cualquier otro valor se rechaza)
    public static final String FILTRO_PENDIENTES = "PENDIENTE";
    public static final String FILTRO_DENUNCIADOS = "DENUNCIADOS";
    public static final String FILTRO_PUBLICADOS = "PUBLICADO";
    public static final String FILTRO_RECHAZADOS = "RECHAZADO";
    public static final String FILTRO_TODOS = "TODOS";
    public static final List<String> FILTROS = List.of(FILTRO_PENDIENTES, FILTRO_DENUNCIADOS,
            FILTRO_PUBLICADOS, FILTRO_RECHAZADOS, FILTRO_TODOS);

    public static final String MOTIVO_RECHAZO_DEFECTO = "No cumple las normas de la comunidad";
    private static final int MAX_MOTIVO = 200;

    private final ComentarioRepository comentarioRepository;
    private final DenunciaComentarioRepository denunciaRepository;

    public ModeracionService(ComentarioRepository comentarioRepository,
                             DenunciaComentarioRepository denunciaRepository) {
        this.comentarioRepository = comentarioRepository;
        this.denunciaRepository = denunciaRepository;
    }

    @Transactional(readOnly = true)
    public List<ComentarioModeracionResponse> listar(String filtro) {
        String f = normalizarFiltro(filtro);
        List<Comentario> comentarios = switch (f) {
            case FILTRO_DENUNCIADOS -> comentarioRepository.findPublicadosDenunciados();
            case FILTRO_TODOS -> comentarioRepository.findTodosParaModeracion();
            default -> comentarioRepository.findParaModeracion(EstadoComentario.valueOf(f));
        };
        Map<Long, Map<String, Long>> motivos = motivosPorComentario();
        return comentarios.stream()
                .map(c -> ComentarioModeracionResponse.desde(c, motivos.getOrDefault(c.getId(), Map.of())))
                .toList();
    }

    /** Cantidades para las pestañas del panel y el aviso del panel de administración. */
    @Transactional(readOnly = true)
    public Map<String, Long> resumen() {
        Map<String, Long> resumen = new LinkedHashMap<>();
        resumen.put(FILTRO_PENDIENTES, comentarioRepository.countByEstado(EstadoComentario.PENDIENTE));
        resumen.put(FILTRO_DENUNCIADOS, denunciaRepository.contarPublicadosDenunciados());
        resumen.put(FILTRO_PUBLICADOS, comentarioRepository.countByEstado(EstadoComentario.PUBLICADO));
        resumen.put(FILTRO_RECHAZADOS, comentarioRepository.countByEstado(EstadoComentario.RECHAZADO));
        return resumen;
    }

    /** Comentarios que requieren la atención de un moderador (pendientes + publicados con denuncias). */
    @Transactional(readOnly = true)
    public long porRevisar() {
        return comentarioRepository.countByEstado(EstadoComentario.PENDIENTE)
                + denunciaRepository.contarPublicadosDenunciados();
    }

    /** Publica el comentario y da por resueltas sus denuncias. */
    @Transactional
    public ComentarioModeracionResponse aprobar(Long id) {
        Comentario comentario = buscar(id);
        comentario.publicar();
        denunciaRepository.deleteByComentario(id);
        return ComentarioModeracionResponse.desde(comentario, Map.of());
    }

    /** Rechaza el comentario: deja de mostrarse al público, pero el autor ve el motivo. */
    @Transactional
    public ComentarioModeracionResponse rechazar(Long id, String motivo) {
        String motivoFinal = motivo == null || motivo.isBlank() ? MOTIVO_RECHAZO_DEFECTO : motivo.trim();
        if (motivoFinal.length() > MAX_MOTIVO) {
            throw new ValidacionException("El motivo no puede superar " + MAX_MOTIVO + " caracteres");
        }
        Comentario comentario = buscar(id);
        comentario.rechazar(motivoFinal);
        return ComentarioModeracionResponse.desde(comentario, motivosPorComentario().getOrDefault(id, Map.of()));
    }

    @Transactional
    public void eliminar(Long id) {
        comentarioRepository.delete(buscar(id));
    }

    public static String normalizarFiltro(String filtro) {
        String f = filtro == null || filtro.isBlank() ? FILTRO_PENDIENTES : filtro.trim().toUpperCase(Locale.ROOT);
        if (!FILTROS.contains(f)) {
            throw new ValidacionException("Filtro no válido");
        }
        return f;
    }

    private Comentario buscar(Long id) {
        return comentarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comentario no encontrado"));
    }

    private Map<Long, Map<String, Long>> motivosPorComentario() {
        Map<Long, Map<String, Long>> resultado = new HashMap<>();
        for (Object[] fila : denunciaRepository.contarPorComentarioYMotivo()) {
            resultado.computeIfAbsent((Long) fila[0], k -> new TreeMap<>())
                    .put(fila[1].toString(), (Long) fila[2]);
        }
        return resultado;
    }
}
