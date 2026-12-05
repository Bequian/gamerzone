package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MotivoDenunciaTest {

    @Test
    void listaCerradaDeMotivosConDescripcion() {
        assertThat(MotivoDenuncia.values()).hasSize(4);
        assertThat(MotivoDenuncia.ILEGAL.getDescripcion()).isEqualTo("Contenido ilegal");
        assertThat(MotivoDenuncia.valueOf("SPAM").getDescripcion()).contains("Spam");
    }

    @Test
    void unMotivoInventadoNoExiste() {
        assertThatThrownBy(() -> MotivoDenuncia.valueOf("<script>")).isInstanceOf(IllegalArgumentException.class);
    }
}
