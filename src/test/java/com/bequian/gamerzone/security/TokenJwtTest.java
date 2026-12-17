package com.bequian.gamerzone.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class TokenJwtTest {

    @Test
    void guardaLosDatosDelToken() {
        Instant inicio = Instant.parse("2026-12-17T10:00:00Z");
        Instant expira = Instant.parse("2026-12-17T10:30:00Z");
        TokenJwt token = new TokenJwt("user", "abc", 2, inicio, expira);

        assertThat(token.username()).isEqualTo("user");
        assertThat(token.id()).isEqualTo("abc");
        assertThat(token.version()).isEqualTo(2);
        assertThat(token.inicioSesion()).isEqualTo(inicio);
        assertThat(token.expiracion()).isEqualTo(expira);
        assertThat(token).isEqualTo(new TokenJwt("user", "abc", 2, inicio, expira));
    }
}
