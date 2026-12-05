package com.bequian.gamerzone.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Revisión automática de comentarios antes de publicarlos.
 * Si detecta lenguaje ofensivo, posible contenido ilegal o enlaces externos, el comentario
 * NO se publica: queda pendiente de revisión por un moderador (no se rechaza automáticamente,
 * para no castigar falsos positivos).
 */
@Component
public class FiltroContenido {

    public static final String MOTIVO_OFENSIVO = "Posible lenguaje ofensivo o discriminatorio";
    public static final String MOTIVO_ILEGAL = "Posible contenido ilegal";
    public static final String MOTIVO_ENLACE = "Contiene enlaces externos";

    // Palabras completas (se comparan después de normalizar: minúsculas, sin tildes y sin "leetspeak")
    private static final Set<String> OFENSIVAS = Set.of(
            "idiota", "imbecil", "estupido", "estupida", "tarado", "tarada", "retrasado", "mongolico",
            "weon", "weona", "huevon", "huevona", "conchetumare", "ctm", "culiao", "culia",
            "puta", "puto", "mierda", "maricon", "pendejo", "pendeja", "cabron", "gilipollas",
            "perra", "zorra", "hijueputa", "malparido");

    // Frases asociadas a actividades ilegales
    private static final List<String> ILEGALES = List.of(
            "vendo drogas", "venta de drogas", "cocaina", "pasta base", "vendo marihuana",
            "cuentas robadas", "vendo cuentas", "tarjetas clonadas", "datos de tarjetas",
            "juegos piratas", "keygen", "ataque ddos", "doxear", "doxxear");

    private static final Pattern ENLACE = Pattern.compile(
            "(https?://|www\\.|\\b[a-z0-9-]+\\.(com|net|org|cl|io|gg|ly|xyz|ru|tk|link)\\b)");

    private static final Pattern NO_LETRA = Pattern.compile("[^a-z0-9ñ]+");
    private static final Pattern MARCAS = Pattern.compile("\\p{M}+");
    private static final Pattern REPETIDAS = Pattern.compile("([a-z])\\1{2,}");

    /** Devuelve el motivo por el que el comentario debe revisarse, o vacío si se puede publicar. */
    public Optional<String> revisar(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String minusculas = sinTildes(texto.toLowerCase(Locale.ROOT));
        if (ENLACE.matcher(minusculas).find()) {
            return Optional.of(MOTIVO_ENLACE);
        }
        String normalizado = normalizar(minusculas);
        for (String palabra : normalizado.split(" ")) {
            if (OFENSIVAS.contains(palabra)) {
                return Optional.of(MOTIVO_OFENSIVO);
            }
        }
        String conEspacios = " " + normalizado + " ";
        for (String frase : ILEGALES) {
            if (conEspacios.contains(" " + frase + " ")) {
                return Optional.of(MOTIVO_ILEGAL);
            }
        }
        return Optional.empty();
    }

    // "1d10t4" → "idiota", "estuuupido" → "estupido", "¡Imbécil!" → "imbecil"
    String normalizar(String minusculasSinTildes) {
        String texto = minusculasSinTildes
                .replace('0', 'o').replace('1', 'i').replace('3', 'e').replace('4', 'a')
                .replace('5', 's').replace('7', 't').replace('@', 'a').replace('$', 's');
        texto = REPETIDAS.matcher(texto).replaceAll("$1");
        return NO_LETRA.matcher(texto).replaceAll(" ").trim();
    }

    private static String sinTildes(String texto) {
        return MARCAS.matcher(Normalizer.normalize(texto, Normalizer.Form.NFD)).replaceAll("");
    }
}
