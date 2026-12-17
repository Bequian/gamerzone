package com.bequian.gamerzone.security;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bequian.gamerzone.repository.UsuarioRepository;

/**
 * Ciclo de vida de los tokens JWT de la API: emisión, renovación y revocación.
 *
 * Protección contra el robo de tokens (token hijacking):
 * - Los tokens duran poco (gamerzone.jwt.expiracion-minutos) y solo viajan por HTTPS.
 * - Al renovar, el token anterior queda revocado (rotación): un token robado deja de servir
 *   en cuanto el dueño lo renueva.
 * - Una sesión no se puede renovar indefinidamente (gamerzone.jwt.sesion-maxima-horas).
 * - Cerrar sesión revoca el token; "cerrar todas" o cambiar la contraseña o los roles
 *   invalida todos los tokens del usuario (versión de tokens guardada en la BD).
 */
@Service
public class ControlSesionesJwt {

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    // Tokens revocados (id -> expiración). Solo se guardan hasta que expiran por sí solos
    private final Map<String, Instant> revocados = new ConcurrentHashMap<>();

    public ControlSesionesJwt(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    /** Token para un login nuevo. */
    @Transactional(readOnly = true)
    public String emitir(UserDetails usuario) {
        return jwtService.generarToken(usuario, versionActual(usuario.getUsername()), Instant.now());
    }

    /** Un token con firma válida sigue vigente si no fue revocado y su versión coincide con la del usuario. */
    @Transactional(readOnly = true)
    public boolean vigente(TokenJwt token) {
        return !revocados.containsKey(token.id()) && token.version() == versionActual(token.username());
    }

    /**
     * Entrega un token nuevo para la misma sesión y revoca el actual.
     * Lanza SesionExpiradaException si la sesión superó la duración máxima.
     */
    @Transactional(readOnly = true)
    public String renovar(TokenJwt actual, UserDetails usuario) {
        Instant limite = actual.inicioSesion().plusSeconds(jwtService.getSesionMaximaSegundos());
        if (Instant.now().isAfter(limite)) {
            throw new SesionExpiradaException();
        }
        revocar(actual);
        return jwtService.generarToken(usuario, versionActual(usuario.getUsername()), actual.inicioSesion());
    }

    /** Cierra la sesión de este token. */
    public void revocar(TokenJwt token) {
        Instant ahora = Instant.now();
        revocados.values().removeIf(expiracion -> expiracion.isBefore(ahora));   // limpieza
        revocados.put(token.id(), token.expiracion());
    }

    /** Cierra todas las sesiones del usuario en la API. */
    @Transactional
    public void cerrarTodas(String username) {
        usuarioRepository.findByUsername(normalizar(username)).ifPresent(usuario -> {
            usuario.invalidarTokens();
            usuarioRepository.save(usuario);
        });
    }

    int cantidadRevocados() {
        return revocados.size();
    }

    // -1 si el usuario ya no existe: ningún token coincide
    private int versionActual(String username) {
        return usuarioRepository.findByUsername(normalizar(username))
                .map(u -> u.getVersionToken())
                .orElse(-1);
    }

    private static String normalizar(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    /** La sesión superó la duración máxima: hay que iniciar sesión de nuevo. */
    public static class SesionExpiradaException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public SesionExpiradaException() {
            super("La sesión superó su duración máxima; inicia sesión nuevamente");
        }
    }
}
