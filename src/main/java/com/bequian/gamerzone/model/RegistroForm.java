package com.bequian.gamerzone.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Datos que llegan desde el formulario de registro
public class RegistroForm {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 60, message = "El nombre no puede superar los 60 caracteres")
    private String nombre;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Ingresa un correo válido")
    @Size(max = 100, message = "El correo no puede superar los 100 caracteres")
    private String correo;

    // BCrypt solo considera los primeros 72 bytes, por eso el máximo
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = PoliticaPassword.LARGO_MINIMO, max = PoliticaPassword.LARGO_MAXIMO,
          message = PoliticaPassword.MENSAJE_LARGO)
    @Pattern(regexp = PoliticaPassword.REGEX_LETRA_Y_NUMERO, message = PoliticaPassword.MENSAJE_LETRA_Y_NUMERO)
    private String password;

    @NotBlank(message = "Confirma tu contraseña")
    private String confirmarPassword;

    // Tipo de cuenta: jugador (por defecto) o empresa que publica marcas. Lista blanca
    @NotBlank(message = "Elige el tipo de cuenta")
    @Pattern(regexp = TIPO_JUGADOR + "|" + TIPO_EMPRESA, message = "Tipo de cuenta no válido")
    private String tipoCuenta = TIPO_JUGADOR;

    public static final String TIPO_JUGADOR = "JUGADOR";
    public static final String TIPO_EMPRESA = "EMPRESA";

    public boolean esEmpresa() {
        return TIPO_EMPRESA.equals(tipoCuenta);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getConfirmarPassword() { return confirmarPassword; }
    public void setConfirmarPassword(String confirmarPassword) { this.confirmarPassword = confirmarPassword; }

    public String getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(String tipoCuenta) { this.tipoCuenta = tipoCuenta; }
}
