package com.bequian.gamerzone.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class MarcaRequestTest {

    @Test
    void guardaLosDatosEnviados() {
        MarcaRequest r = new MarcaRequest("Marca", "Rubro", "Mensaje", "Oferta", List.of("INICIO"), List.of(1L));
        assertThat(r.nombre()).isEqualTo("Marca");
        assertThat(r.rubro()).isEqualTo("Rubro");
        assertThat(r.mensaje()).isEqualTo("Mensaje");
        assertThat(r.oferta()).isEqualTo("Oferta");
        assertThat(r.secciones()).containsExactly("INICIO");
        assertThat(r.eventos()).containsExactly(1L);
    }
}
