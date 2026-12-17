package com.bequian.gamerzone.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/**
 * Genera y valida los tokens JWT.
 * Estructura del token: HEADER.PAYLOAD.SIGNATURE (firma HMAC-SHA256 con la clave secreta).
 */
@Service
public class JwtService {

    private static final String EMISOR = "gamerzone";
    private static final String CLAIM_VERSION = "ver";
    private static final String CLAIM_INICIO = "ini";
    private static final long SESION_MAXIMA_HORAS_POR_DEFECTO = 8;

    private final SecretKey clave;
    private final long expiracionMinutos;
    private final long sesionMaximaHoras;

    @Autowired
    public JwtService(@Value("${gamerzone.jwt.secret}") String secretoBase64,
                      @Value("${gamerzone.jwt.expiracion-minutos}") long expiracionMinutos,
                      @Value("${gamerzone.jwt.sesion-maxima-horas:8}") long sesionMaximaHoras) {
        // La clave debe tener al menos 256 bits (32 bytes) para HS256; si es más corta, Keys lanza un error
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        this.expiracionMinutos = expiracionMinutos;
        this.sesionMaximaHoras = sesionMaximaHoras;
    }

    public JwtService(String secretoBase64, long expiracionMinutos) {
        this(secretoBase64, expiracionMinutos, SESION_MAXIMA_HORAS_POR_DEFECTO);
    }

    /** Token de una sesión nueva, con versión 0 (se usa en los tests de la firma). */
    public String generarToken(UserDetails usuario) {
        return generarToken(usuario, 0, Instant.now());
    }

    /**
     * Genera un token. "version" es la versión de tokens del usuario en la BD e "inicioSesion"
     * el momento del login original (al renovar se conserva, para limitar la duración total de la sesión).
     */
    public String generarToken(UserDetails usuario, int version, Instant inicioSesion) {
        Instant ahora = Instant.now();
        List<String> roles = usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return Jwts.builder()
                .id(UUID.randomUUID().toString())          // identificador único: permite revocar este token
                .subject(usuario.getUsername())            // a quién pertenece el token
                .claim("roles", roles)                     // dato informativo para el cliente
                .claim(CLAIM_VERSION, version)             // si la versión del usuario cambia, el token deja de valer
                .claim(CLAIM_INICIO, inicioSesion.getEpochSecond())
                .issuer(EMISOR)                            // quién lo emitió
                .issuedAt(Date.from(ahora))                // cuándo se emitió
                .expiration(Date.from(ahora.plus(expiracionMinutos, ChronoUnit.MINUTES)))
                .signWith(clave)                           // firma: si alguien modifica el token, deja de ser válido
                .compact();
    }

    /**
     * Valida el token y devuelve sus datos.
     * Lanza JwtException si la firma no es válida, si expiró, si no lo emitió GamerZone o si le faltan datos.
     */
    public TokenJwt leer(String token) {
        Claims claims = leerClaims(token);
        Integer version = claims.get(CLAIM_VERSION, Integer.class);
        Long inicio = claims.get(CLAIM_INICIO, Long.class);
        if (claims.getId() == null || version == null || inicio == null) {
            throw new JwtException("Token incompleto");
        }
        return new TokenJwt(claims.getSubject(), claims.getId(), version,
                Instant.ofEpochSecond(inicio), claims.getExpiration().toInstant());
    }

    public long getExpiracionSegundos() {
        return expiracionMinutos * 60;
    }

    /** Duración máxima de una sesión de la API, sumando todas sus renovaciones. */
    public long getSesionMaximaSegundos() {
        return sesionMaximaHoras * 3600;
    }

    private Claims leerClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)          // fija el algoritmo HMAC: rechaza tokens "alg: none" u otras claves
                .requireIssuer(EMISOR)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
