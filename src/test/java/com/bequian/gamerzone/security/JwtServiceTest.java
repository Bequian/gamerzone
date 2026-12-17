package com.bequian.gamerzone.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

// Prueba unitaria: se crea el servicio con una clave de prueba, sin levantar Spring
class JwtServiceTest {

    private static final String CLAVE = "dGVzdC1zZWNyZXQtcGFyYS1qd3QtZ2FtZXJ6b25lLTMyYg==";
    private static final String OTRA_CLAVE = "b3RyYS1jbGF2ZS1kaXN0aW50YS1wYXJhLWp3dC0zMmJ5dGVz";

    private final JwtService servicio = new JwtService(CLAVE, 60);
    private final UserDetails usuario = User.withUsername("admin").password("x").roles("USER", "ADMIN").build();

    @Test
    void generaUnTokenConTodosSusDatos() {
        Instant inicio = Instant.now().minus(10, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.SECONDS);
        String token = servicio.generarToken(usuario, 4, inicio);
        assertThat(token.split("\\.")).hasSize(3);   // cabecera.carga.firma

        TokenJwt datos = servicio.leer(token);
        assertThat(datos.username()).isEqualTo("admin");
        assertThat(datos.version()).isEqualTo(4);
        assertThat(datos.inicioSesion()).isEqualTo(inicio);
        assertThat(datos.id()).isNotBlank();
        assertThat(datos.expiracion()).isAfter(Instant.now().plus(59, ChronoUnit.MINUTES));
        assertThat(servicio.getExpiracionSegundos()).isEqualTo(3600);
        assertThat(servicio.getSesionMaximaSegundos()).isEqualTo(8 * 3600);
    }

    @Test
    void cadaTokenTieneUnIdentificadorDistinto() {
        TokenJwt uno = servicio.leer(servicio.generarToken(usuario));
        TokenJwt dos = servicio.leer(servicio.generarToken(usuario));
        assertThat(uno.id()).isNotEqualTo(dos.id());
        assertThat(uno.version()).isZero();
    }

    @Test
    void rechazaTokensAlteradosOFirmadosConOtraClave() {
        String token = servicio.generarToken(usuario);
        String alterado = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");
        assertThatThrownBy(() -> servicio.leer(alterado)).isInstanceOf(JwtException.class);

        String ajeno = new JwtService(OTRA_CLAVE, 60).generarToken(usuario);
        assertThatThrownBy(() -> servicio.leer(ajeno)).isInstanceOf(JwtException.class);
    }

    @Test
    void rechazaTokensExpirados() {
        String expirado = new JwtService(CLAVE, -1).generarToken(usuario);
        assertThatThrownBy(() -> servicio.leer(expirado)).isInstanceOf(JwtException.class);
    }

    @Test
    void rechazaTokensDeOtroEmisorOSinLosDatosDeSesion() {
        SecretKey clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(CLAVE));
        Date expira = Date.from(Instant.now().plus(5, ChronoUnit.MINUTES));

        String otroEmisor = Jwts.builder().subject("admin").issuer("otro-sitio").expiration(expira)
                .signWith(clave).compact();
        assertThatThrownBy(() -> servicio.leer(otroEmisor)).isInstanceOf(JwtException.class);

        // Firmado con la clave correcta pero sin id, versión ni inicio de sesión (formato antiguo)
        String incompleto = Jwts.builder().subject("admin").issuer("gamerzone").expiration(expira)
                .signWith(clave).compact();
        assertThatThrownBy(() -> servicio.leer(incompleto)).isInstanceOf(JwtException.class)
                .hasMessage("Token incompleto");

        String sinInicio = Jwts.builder().id("x").subject("admin").issuer("gamerzone").claim("ver", 0)
                .expiration(expira).signWith(clave).compact();
        assertThatThrownBy(() -> servicio.leer(sinInicio)).isInstanceOf(JwtException.class);

        String sinVersion = Jwts.builder().id("x").subject("admin").issuer("gamerzone").claim("ini", 1L)
                .expiration(expira).signWith(clave).compact();
        assertThatThrownBy(() -> servicio.leer(sinVersion)).isInstanceOf(JwtException.class);
    }
}
