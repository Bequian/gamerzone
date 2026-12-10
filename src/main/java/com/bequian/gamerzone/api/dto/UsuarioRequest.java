package com.bequian.gamerzone.api.dto;

import java.util.List;

import jakarta.validation.constraints.Email;
import com.bequian.gamerzone.model.PoliticaPassword;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Cuerpo JSON para crear un usuario desde la API de administración
public record UsuarioRequest(
        @NotBlank @Size(max = 60) String nombre,
        @NotBlank @Email @Size(max = 100) String correo,
        @NotBlank @Size(min = PoliticaPassword.LARGO_MINIMO, max = PoliticaPassword.LARGO_MAXIMO)
        @Pattern(regexp = PoliticaPassword.REGEX_LETRA_Y_NUMERO, message = PoliticaPassword.MENSAJE_LETRA_Y_NUMERO)
        String password,
        @NotNull(message = "Indica los roles") List<String> roles) {
}
