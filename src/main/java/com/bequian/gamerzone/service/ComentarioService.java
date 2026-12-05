package com.bequian.gamerzone.service;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bequian.gamerzone.api.dto.ComentarioRequest;
import com.bequian.gamerzone.api.dto.ComentarioResponse;
import com.bequian.gamerzone.api.dto.ComentariosResponse;
import com.bequian.gamerzone.model.Comentario;
import com.bequian.gamerzone.model.DenunciaComentario;
import com.bequian.gamerzone.model.Evento;
import com.bequian.gamerzone.model.MotivoDenuncia;
import com.bequian.gamerzone.model.Usuario;
import com.bequian.gamerzone.repository.ComentarioRepository;
import com.bequian.gamerzone.repository.DenunciaComentarioRepository;
import com.bequian.gamerzone.repository.EventoRepository;
import com.bequian.gamerzone.repository.UsuarioRepository;

@Service
public class ComentarioService {

    // Con esta cantidad de denuncias de usuarios distintos, el comentario se oculta hasta que un moderador lo revise
    public static final int UMBRAL_DENUNCIAS = 3;
    public static final String MOTIVO_DENUNCIAS = "Ocultado por denuncias de la comunidad";
    public static final String MOTIVO_EDICION = "Comentario editado, pendiente de revisión";

    // Resultado de guardar: si es nuevo y si quedó publicado o en revisión
    public record Guardado(boolean creado, ComentarioResponse comentario) {

        public boolean publicado() {
            return "PUBLICADO".equals(comentario.estado());
        }
    }

    private final ComentarioRepository comentarioRepository;
    private final DenunciaComentarioRepository denunciaRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;
    private final FiltroContenido filtro;

    public ComentarioService(ComentarioRepository comentarioRepository,
                             DenunciaComentarioRepository denunciaRepository,
                             EventoRepository eventoRepository,
                             UsuarioRepository usuarioRepository,
                             FiltroContenido filtro) {
        this.comentarioRepository = comentarioRepository;
        this.denunciaRepository = denunciaRepository;
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
        this.filtro = filtro;
    }

    /**
     * Comentarios visibles para el usuario: todos los PUBLICADOS y, además, el suyo aunque esté en revisión
     * o rechazado (para que sepa en qué estado está). La valoración promedio solo considera los publicados.
     */
    @Transactional(readOnly = true)
    public ComentariosResponse listar(Long eventoId, String usernameActual) {
        verificarEvento(eventoId);
        Set<Long> denunciados = usernameActual == null ? Set.of()
                : new HashSet<>(denunciaRepository.findComentariosDenunciadosPor(eventoId, usernameActual));

        List<Comentario> visibles = comentarioRepository.findByEventoConAutor(eventoId).stream()
                .filter(c -> c.isPublicado() || esAutor(c, usernameActual))
                .toList();
        List<ComentarioResponse> comentarios = visibles.stream()
                .map(c -> aResponse(c, usernameActual, denunciados.contains(c.getId())))
                .toList();

        List<Comentario> publicados = visibles.stream().filter(Comentario::isPublicado).toList();
        Double promedio = publicados.isEmpty() ? null
                : Math.round(publicados.stream().mapToInt(Comentario::getValoracion).average().orElse(0) * 10) / 10.0;
        return new ComentariosResponse(promedio, publicados.size(), comentarios);
    }

    /**
     * Crea el comentario del usuario o, si ya había comentado este evento, lo actualiza.
     * Antes de publicarlo pasa por el filtro automático: si es sospechoso queda PENDIENTE de revisión.
     */
    @Transactional
    public Guardado guardar(Long eventoId, String username, ComentarioRequest request) {
        Evento evento = verificarEvento(eventoId);
        String texto = request.texto().trim();
        int valoracion = request.valoracion();
        Optional<String> sospecha = filtro.revisar(texto);

        return comentarioRepository.findByEventoIdAndUsuarioUsername(eventoId, username)
                .map(existente -> {
                    existente.actualizar(texto, valoracion);
                    if (sospecha.isPresent()) {
                        existente.enviarARevision(sospecha.get());
                    } else if (!existente.isPublicado()) {
                        // Un comentario en revisión o rechazado no se publica solo por editarlo
                        existente.enviarARevision(MOTIVO_EDICION);
                    }
                    return new Guardado(false, aResponse(existente, username, false));
                })
                .orElseGet(() -> {
                    Usuario usuario = buscarUsuario(username);
                    Comentario nuevo = new Comentario(evento, usuario, texto, valoracion);
                    sospecha.ifPresent(nuevo::enviarARevision);
                    return new Guardado(true, aResponse(comentarioRepository.save(nuevo), username, false));
                });
    }

    /**
     * Denuncia un comentario publicado. Al llegar a UMBRAL_DENUNCIAS se oculta (pasa a revisión).
     * Devuelve true si el comentario quedó oculto.
     */
    @Transactional
    public synchronized boolean denunciar(Long eventoId, Long comentarioId, String username, MotivoDenuncia motivo) {
        Comentario comentario = comentarioRepository.findByIdAndEventoConAutor(comentarioId, eventoId)
                .filter(Comentario::isPublicado)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comentario no encontrado"));
        if (esAutor(comentario, username)) {
            throw new ValidacionException("No puedes denunciar tu propio comentario");
        }
        if (denunciaRepository.existsByComentarioIdAndUsuarioUsername(comentarioId, username)) {
            throw new ValidacionException("Ya denunciaste este comentario");
        }
        denunciaRepository.save(new DenunciaComentario(comentario, buscarUsuario(username), motivo));

        if (denunciaRepository.countByComentarioId(comentarioId) >= UMBRAL_DENUNCIAS) {
            comentario.enviarARevision(MOTIVO_DENUNCIAS);
            return true;
        }
        return false;
    }

    /**
     * Elimina un comentario. Solo puede hacerlo su autor o un ADMIN (control de acceso a nivel
     * de objeto: no basta con estar autenticado, OWASP A01).
     */
    @Transactional
    public void eliminar(Long eventoId, Long comentarioId, String username, boolean esAdmin) {
        Comentario comentario = comentarioRepository.findByIdAndEventoConAutor(comentarioId, eventoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comentario no encontrado"));

        if (!esAdmin && !esAutor(comentario, username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes eliminar tus propios comentarios");
        }
        comentarioRepository.delete(comentario);
    }

    private static boolean esAutor(Comentario c, String username) {
        return c.getUsuario().getUsername().equals(username);
    }

    private ComentarioResponse aResponse(Comentario c, String usernameActual, boolean denunciadoPorMi) {
        Usuario autor = c.getUsuario();
        boolean propio = esAutor(c, usernameActual);
        return new ComentarioResponse(c.getId(), autor.getNombre(), c.getTexto(), c.getValoracion(),
                c.getFecha(), propio, c.getEstado().name(),
                propio ? c.getMotivoModeracion() : null, denunciadoPorMi);
    }

    private Evento verificarEvento(Long eventoId) {
        return eventoRepository.findById(eventoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
    }

    private Usuario buscarUsuario(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no válido"));
    }
}
