package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SeccionPublicidadTest {

    @Test
    void cadaSeccionTieneUnaEtiquetaParaMostrar() {
        assertThat(SeccionPublicidad.values())
                .containsExactly(SeccionPublicidad.INICIO, SeccionPublicidad.EVENTOS, SeccionPublicidad.DETALLE_EVENTO);
        assertThat(SeccionPublicidad.INICIO.getEtiqueta()).isEqualTo("Página de inicio");
        assertThat(SeccionPublicidad.EVENTOS.getEtiqueta()).isEqualTo("Búsqueda de eventos");
        assertThat(SeccionPublicidad.DETALLE_EVENTO.getEtiqueta()).isEqualTo("Detalle de cada evento");
    }
}
