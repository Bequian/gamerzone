package com.bequian.gamerzone.security;

import java.time.Instant;

/**
 * Datos de un token JWT ya validado (firma, emisor y expiración correctos).
 *
 * @param username     dueño del token (claim "sub")
 * @param id           identificador único del token (claim "jti"), permite revocarlo
 * @param version      versión de tokens del usuario al emitirlo (claim "ver")
 * @param inicioSesion cuándo inició sesión el usuario (claim "ini"); se conserva al renovar
 * @param expiracion   cuándo expira (claim "exp")
 */
public record TokenJwt(String username, String id, int version, Instant inicioSesion, Instant expiracion) {
}
