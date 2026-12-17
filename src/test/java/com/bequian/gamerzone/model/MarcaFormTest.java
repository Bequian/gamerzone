package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.bequian.gamerzone.api.dto.MarcaRequest;

class MarcaFormTest {

    @Test
    void seCargaDesdeUnaMarcaYSeConvierteEnRequest() {
        Usuario empresa = new Usuario("empresa", "hash", "Empresa", Set.of("USER", "EMPRESA"));
        Marca marca = new Marca(empresa, "NovaNet", "Internet", "Fibra óptica", "3 meses gratis",
                EnumSet.of(SeccionPublicidad.INICIO), Set.of(3L));

        MarcaForm form = MarcaForm.desde(marca);

        assertThat(form.getNombre()).isEqualTo("NovaNet");
        assertThat(form.getRubro()).isEqualTo("Internet");
        assertThat(form.getMensaje()).isEqualTo("Fibra óptica");
        assertThat(form.getOferta()).isEqualTo("3 meses gratis");
        assertThat(form.getSecciones()).containsExactly("INICIO");
        assertThat(form.getEventos()).containsExactly(3L);
        assertThat(form.aRequest()).isEqualTo(
                new MarcaRequest("NovaNet", "Internet", "Fibra óptica", "3 meses gratis", List.of("INICIO"), List.of(3L)));
    }

    @Test
    void listasNulasQuedanVacias() {
        MarcaForm form = new MarcaForm();
        form.setSecciones(null);
        form.setEventos(null);
        assertThat(form.getSecciones()).isEmpty();
        assertThat(form.getEventos()).isEmpty();
    }
}
