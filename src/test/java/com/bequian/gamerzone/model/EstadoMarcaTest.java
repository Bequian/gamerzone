package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EstadoMarcaTest {

    @Test
    void tieneLosTresEstadosDeRevision() {
        assertThat(EstadoMarca.values())
                .containsExactly(EstadoMarca.PENDIENTE, EstadoMarca.APROBADA, EstadoMarca.RECHAZADA);
        assertThat(EstadoMarca.valueOf("APROBADA")).isEqualTo(EstadoMarca.APROBADA);
    }
}
