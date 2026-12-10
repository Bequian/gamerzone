package com.bequian.gamerzone.api.dto;

import java.util.List;

import com.bequian.gamerzone.model.PoliticaPassword;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Cuerpo JSON para editar un usuario. La contraseña es opcional: si no viene, no se cambia.
public record UsuarioActualizarRequest(
        @NotBlank @Size(max = 60) String nombre,
        @NotNull(message = "Indica los roles") List<String> roles,
        @Size(min = PoliticaPassword.LARGO_MINIMO, max = PoliticaPassword.LARGO_MAXIMO)
        @Pattern(regexp = PoliticaPassword.REGEX_LETRA_Y_NUMERO, message = PoliticaPassword.MENSAJE_LETRA_Y_NUMERO)
        String password) {
}
