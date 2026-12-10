package com.bequian.gamerzone.model;

import java.util.regex.Pattern;

/**
 * Política de contraseñas del sitio, definida en un solo lugar.
 * La usan el registro, la API y el panel de administración (antes la expresión regular estaba
 * copiada en cuatro clases: código duplicado).
 * Máximo 72 caracteres porque BCrypt solo considera los primeros 72 bytes.
 */
public final class PoliticaPassword {

    public static final int LARGO_MINIMO = 8;
    public static final int LARGO_MAXIMO = 72;

    // Constantes de compilación: se pueden usar directamente en las anotaciones @Pattern y @Size
    public static final String REGEX_LETRA_Y_NUMERO = "^(?=.*[A-Za-z])(?=.*\\d).+$";
    public static final String MENSAJE_LETRA_Y_NUMERO = "La contraseña debe incluir al menos una letra y un número";
    public static final String MENSAJE_LARGO = "La contraseña debe tener entre 8 y 72 caracteres";
    public static final String MENSAJE_COMPLETO =
            "La contraseña debe tener entre 8 y 72 caracteres, con al menos una letra y un número";

    private static final Pattern LETRA_Y_NUMERO = Pattern.compile(REGEX_LETRA_Y_NUMERO);

    private PoliticaPassword() {
    }

    public static boolean esValida(String password) {
        return password != null
                && password.length() >= LARGO_MINIMO
                && password.length() <= LARGO_MAXIMO
                && LETRA_Y_NUMERO.matcher(password).matches();
    }
}
