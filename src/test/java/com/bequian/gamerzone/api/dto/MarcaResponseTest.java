package com.bequian.gamerzone.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.bequian.gamerzone.model.Marca;
import com.bequian.gamerzone.model.SeccionPublicidad;
import com.bequian.gamerzone.model.Usuario;

class MarcaResponseTest {

    @Test
    void muestraElNombreDeLaEmpresaYNoSuCorreo() {
        Usuario empresa = new Usuario("ventas@hexagear.cl", "hash", "HexaGear SpA", Set.of("USER", "EMPRESA"));
        Marca marca = new Marca(empresa, "HexaGear", "Periféricos", "Teclados", null,
                EnumSet.of(SeccionPublicidad.EVENTOS, SeccionPublicidad.INICIO), Set.of(9L, 2L));
        marca.rechazar("Falta información");

        MarcaResponse r = MarcaResponse.desde(marca);

        assertThat(r.empresa()).isEqualTo("HexaGear SpA");
        assertThat(r.toString()).doesNotContain("ventas@hexagear.cl");
        assertThat(r.secciones()).containsExactly("EVENTOS", "INICIO");
        assertThat(r.eventos()).containsExactly(2L, 9L);
        assertThat(r.estado()).isEqualTo("RECHAZADA");
        assertThat(r.motivoRechazo()).isEqualTo("Falta información");
        assertThat(r.oferta()).isNull();
        assertThat(r.nombre()).isEqualTo("HexaGear");
        assertThat(r.rubro()).isEqualTo("Periféricos");
        assertThat(r.mensaje()).isEqualTo("Teclados");
        assertThat(r.id()).isNull();
    }
}
