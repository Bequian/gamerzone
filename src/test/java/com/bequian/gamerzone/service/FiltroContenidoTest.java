package com.bequian.gamerzone.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

// Prueba unitaria del filtro automático de comentarios (sin Spring)
class FiltroContenidoTest {

    private final FiltroContenido filtro = new FiltroContenido();

    @ParameterizedTest
    @ValueSource(strings = {
        "Excelente torneo, muy bien organizado",
        "La comida estaba regular, pero el ambiente genial",
        "¿Habrá estacionamiento el sábado?",
        "Me encantó el cosplay de Zelda 10/10"})
    void comentariosNormalesSePublican(String texto) {
        assertThat(filtro.revisar(texto)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void textoVacioNoSeMarca(String texto) {
        assertThat(filtro.revisar(texto)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "El organizador es un idiota",
        "¡IMBÉCIL!",
        "qué evento más estuuuupido",
        "eres un 1d10t4",
        "w3on fome"})
    void detectaLenguajeOfensivoAunqueEsteDisfrazado(String texto) {
        assertThat(filtro.revisar(texto)).contains(FiltroContenido.MOTIVO_OFENSIVO);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "vendo cuentas de Valorant baratas",
        "Tengo KEYGEN para el juego",
        "venta de drogas en la entrada"})
    void detectaPosibleContenidoIlegal(String texto) {
        assertThat(filtro.revisar(texto)).contains(FiltroContenido.MOTIVO_ILEGAL);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Entradas más baratas en http://estafa.example",
        "visita www.ofertas-gamer.com",
        "compra en tienda-falsa.xyz"})
    void detectaEnlacesExternos(String texto) {
        assertThat(filtro.revisar(texto)).contains(FiltroContenido.MOTIVO_ENLACE);
    }

    @Test
    void noMarcaPalabrasQueSoloContienenUnaOfensiva() {
        // "computador" contiene "puta" dentro, pero no es la palabra completa
        assertThat(filtro.revisar("Llevé mi computador a la LAN")).isEmpty();
    }

    @Test
    void normalizarQuitaLeetspeakRepeticionesYSignos() {
        assertThat(filtro.normalizar("h0l4!!! qu3 t4aaal")).isEqualTo("hola que tal");
    }
}
