package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class MarcaTest {

    private final Usuario empresa = new Usuario("empresa", "hash", "Empresa", Set.of("USER", "EMPRESA"));

    private Marca nueva() {
        return new Marca(empresa, "HexaGear", "Periféricos", "Teclados mecánicos", "15% dcto.",
                EnumSet.of(SeccionPublicidad.INICIO), Set.of(7L));
    }

    @Test
    void unaMarcaNuevaQuedaPendienteConSusDatos() {
        Marca marca = nueva();
        assertThat(marca.getId()).isNull();
        assertThat(marca.getEmpresa()).isSameAs(empresa);
        assertThat(marca.getNombre()).isEqualTo("HexaGear");
        assertThat(marca.getRubro()).isEqualTo("Periféricos");
        assertThat(marca.getMensaje()).isEqualTo("Teclados mecánicos");
        assertThat(marca.getOferta()).isEqualTo("15% dcto.");
        assertThat(marca.getSecciones()).containsExactly(SeccionPublicidad.INICIO);
        assertThat(marca.getEventos()).containsExactly(7L);
        assertThat(marca.getEstado()).isEqualTo(EstadoMarca.PENDIENTE);
        assertThat(marca.getActualizada()).isNotNull();
        assertThat(marca.publicada()).isFalse();
        assertThat(marca.muestraEn(SeccionPublicidad.INICIO)).isTrue();
        assertThat(marca.muestraEn(SeccionPublicidad.EVENTOS)).isFalse();
        assertThat(marca.presenteEn(7L)).isTrue();
        assertThat(marca.presenteEn(8L)).isFalse();
    }

    @Test
    void aprobarRechazarYEditarCambianElEstado() {
        Marca marca = nueva();
        marca.rechazar("Mensaje engañoso");
        assertThat(marca.getEstado()).isEqualTo(EstadoMarca.RECHAZADA);
        assertThat(marca.getMotivoRechazo()).isEqualTo("Mensaje engañoso");

        marca.aprobar();
        assertThat(marca.publicada()).isTrue();
        assertThat(marca.getMotivoRechazo()).isNull();

        // Editar una marca aprobada la devuelve a revisión
        marca.actualizar("HexaGear Pro", "Periféricos", "Nuevo mensaje", null,
                EnumSet.of(SeccionPublicidad.EVENTOS), Set.of());
        assertThat(marca.getEstado()).isEqualTo(EstadoMarca.PENDIENTE);
        assertThat(marca.getNombre()).isEqualTo("HexaGear Pro");
        assertThat(marca.getOferta()).isNull();
        assertThat(marca.getSecciones()).containsExactly(SeccionPublicidad.EVENTOS);
        assertThat(marca.getEventos()).isEmpty();
    }
}
