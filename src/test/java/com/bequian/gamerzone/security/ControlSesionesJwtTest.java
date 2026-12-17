package com.bequian.gamerzone.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import com.bequian.gamerzone.model.Usuario;
import com.bequian.gamerzone.repository.UsuarioRepository;
import com.bequian.gamerzone.security.ControlSesionesJwt.SesionExpiradaException;

/**
 * Pruebas unitarias del ciclo de vida de los tokens: emisión, rotación al renovar,
 * revocación al cerrar sesión e invalidación por versión.
 */
class ControlSesionesJwtTest {

    private static final String CLAVE = "dGVzdC1zZWNyZXQtcGFyYS1qd3QtZ2FtZXJ6b25lLTMyYg==";

    private final JwtService jwtService = new JwtService(CLAVE, 30, 8);
    private UsuarioRepository usuarioRepository;
    private ControlSesionesJwt control;

    private final Usuario usuario = new Usuario("user", "hash", "Usuario", Set.of("USER"));
    private final UserDetails detalles = User.withUsername("user").password("x").roles("USER").build();

    @BeforeEach
    void preparar() {
        usuarioRepository = mock(UsuarioRepository.class);
        control = new ControlSesionesJwt(jwtService, usuarioRepository);
        when(usuarioRepository.findByUsername("user")).thenReturn(Optional.of(usuario));
    }

    @Test
    void unTokenRecienEmitidoEstaVigente() {
        TokenJwt token = jwtService.leer(control.emitir(detalles));
        assertThat(token.version()).isZero();
        assertThat(control.vigente(token)).isTrue();
    }

    @Test
    void alRenovarSeEntregaOtroTokenYElAnteriorQuedaRevocado() {
        TokenJwt viejo = jwtService.leer(control.emitir(detalles));
        TokenJwt nuevo = jwtService.leer(control.renovar(viejo, detalles));

        assertThat(nuevo.id()).isNotEqualTo(viejo.id());
        assertThat(nuevo.inicioSesion()).isEqualTo(viejo.inicioSesion());   // la sesión es la misma
        assertThat(control.vigente(nuevo)).isTrue();
        assertThat(control.vigente(viejo)).isFalse();   // un token robado deja de servir
    }

    @Test
    void noSePuedeRenovarUnaSesionQueSuperoLaDuracionMaxima() {
        Instant hace9Horas = Instant.now().minus(9, ChronoUnit.HOURS);
        TokenJwt antiguo = jwtService.leer(jwtService.generarToken(detalles, 0, hace9Horas));

        assertThatThrownBy(() -> control.renovar(antiguo, detalles))
                .isInstanceOf(SesionExpiradaException.class)
                .hasMessageContaining("inicia sesión nuevamente");
        assertThat(control.vigente(antiguo)).isTrue();   // no se revoca: simplemente expira solo
    }

    @Test
    void cerrarSesionRevocaElTokenYLimpiaLosQueYaExpiraron() {
        TokenJwt vencido = new TokenJwt("user", "vencido", 0, Instant.now(), Instant.now().minusSeconds(5));
        control.revocar(vencido);
        assertThat(control.cantidadRevocados()).isEqualTo(1);

        TokenJwt token = jwtService.leer(control.emitir(detalles));
        control.revocar(token);

        assertThat(control.vigente(token)).isFalse();
        assertThat(control.cantidadRevocados()).isEqualTo(1);   // el vencido se eliminó de la lista
    }

    @Test
    void cerrarTodasInvalidaLosTokensAnteriores() {
        TokenJwt antes = jwtService.leer(control.emitir(detalles));

        control.cerrarTodas(" USER ");

        assertThat(usuario.getVersionToken()).isEqualTo(1);
        verify(usuarioRepository).save(usuario);
        assertThat(control.vigente(antes)).isFalse();
        assertThat(control.vigente(jwtService.leer(control.emitir(detalles)))).isTrue();
    }

    @Test
    void tokensDeUsuariosInexistentesNoEstanVigentes() {
        UserDetails fantasma = User.withUsername("fantasma").password("x").roles("USER").build();
        TokenJwt token = jwtService.leer(jwtService.generarToken(fantasma, 0, Instant.now()));
        assertThat(control.vigente(token)).isFalse();

        control.cerrarTodas(null);   // sin usuario: no hace nada
        verify(usuarioRepository, never()).save(usuario);
    }
}
