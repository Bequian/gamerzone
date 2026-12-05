package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EstadoComentarioTest {

    @Test
    void cadaEstadoTieneUnaEtiquetaParaMostrar() {
        assertThat(EstadoComentario.values()).containsExactly(
                EstadoComentario.PUBLICADO, EstadoComentario.PENDIENTE, EstadoComentario.RECHAZADO);
        assertThat(EstadoComentario.PENDIENTE.getEtiqueta()).isEqualTo("En revisión");
        assertThat(EstadoComentario.valueOf("RECHAZADO").getEtiqueta()).isEqualTo("Rechazado");
    }
}
