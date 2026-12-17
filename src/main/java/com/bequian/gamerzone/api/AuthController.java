package com.bequian.gamerzone.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bequian.gamerzone.api.dto.ErrorResponse;
import com.bequian.gamerzone.api.dto.LoginRequest;
import com.bequian.gamerzone.api.dto.LoginResponse;
import com.bequian.gamerzone.security.ControlSesionesJwt;
import com.bequian.gamerzone.security.ControlSesionesJwt.SesionExpiradaException;
import com.bequian.gamerzone.security.JwtAuthenticationFilter;
import com.bequian.gamerzone.security.JwtService;
import com.bequian.gamerzone.security.TokenJwt;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final ControlSesionesJwt controlSesiones;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService,
                          ControlSesionesJwt controlSesiones) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.controlSesiones = controlSesiones;
    }

    // [PÚBLICA] Recibe usuario y contraseña; si son correctos devuelve un token JWT
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            Authentication autenticacion = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));

            UserDetails usuario = (UserDetails) autenticacion.getPrincipal();
            return ResponseEntity.ok(respuesta(controlSesiones.emitir(usuario), usuario));

        } catch (AuthenticationException e) {
            // Mensaje genérico: no revela si falló el usuario o la contraseña
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(401, "Usuario o contraseña incorrectos"));
        }
    }

    // [TOKEN] Entrega un token nuevo antes de que expire el actual; el actual queda revocado
    @PostMapping("/renovar")
    public ResponseEntity<?> renovar(@RequestAttribute(JwtAuthenticationFilter.ATRIBUTO_TOKEN) TokenJwt token,
                                     @AuthenticationPrincipal UserDetails usuario) {
        try {
            return ResponseEntity.ok(respuesta(controlSesiones.renovar(token, usuario), usuario));
        } catch (SesionExpiradaException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse(401, e.getMessage()));
        }
    }

    // [TOKEN] Cierra la sesión: el token deja de funcionar aunque no haya expirado
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestAttribute(JwtAuthenticationFilter.ATRIBUTO_TOKEN) TokenJwt token) {
        controlSesiones.revocar(token);
        return ResponseEntity.noContent().build();
    }

    // [TOKEN] Cierra todas las sesiones del usuario (por ejemplo, si cree que le robaron un token)
    @PostMapping("/logout-todas")
    public ResponseEntity<Void> logoutTodas(@AuthenticationPrincipal UserDetails usuario) {
        controlSesiones.cerrarTodas(usuario.getUsername());
        return ResponseEntity.noContent().build();
    }

    private LoginResponse respuesta(String token, UserDetails usuario) {
        List<String> roles = usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        return new LoginResponse(token, "Bearer", jwtService.getExpiracionSegundos(), usuario.getUsername(), roles);
    }
}
