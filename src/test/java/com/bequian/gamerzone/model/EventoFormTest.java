package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.bequian.gamerzone.api.dto.EventoRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

// Formulario web de eventos: mismas reglas que la API, con organizadores y expositores uno por línea
class EventoFormTest {

    private static final Validator VALIDADOR = Validation.buildDefaultValidatorFactory().getValidator();

    private static EventoForm valido() {
        EventoForm f = new EventoForm();
        f.setTitulo("Torneo de prueba");
        f.setCategoria("Torneo");
        f.setDescripcion("Descripción");
        f.setFecha(LocalDate.now().plusDays(5));
        f.setHora(LocalTime.of(18, 30));
        f.setUbicacion("Santiago");
        f.setDireccion("Av. Siempre Viva 123");
        f.setOrganizadores(" Club A \r\n\r\nClub B\n");
        f.setExpositores("Expositor 1");
        f.setComida(true);
        f.setDestacado(true);
        return f;
    }

    private static Set<String> errores(EventoForm f) {
        return VALIDADOR.validate(f).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    void unFormularioCompletoEsValidoYSeConvierteEnRequest() {
        EventoForm f = valido();
        assertThat(errores(f)).isEmpty();

        EventoRequest r = f.aRequest();
        assertThat(r.organizadores()).containsExactly("Club A", "Club B");   // líneas limpias, sin vacías
        assertThat(r.expositores()).containsExactly("Expositor 1");
        assertThat(r.servicios()).isEqualTo(new ServiciosEvento(false, false, true, false));
        assertThat(r.destacado()).isTrue();
        assertThat(r.hora()).isEqualTo(LocalTime.of(18, 30));
    }

    @Test
    void camposObligatoriosYFechaPasada() {
        EventoForm f = new EventoForm();
        f.setFecha(LocalDate.now().minusDays(1));
        f.setOrganizadores(null);
        f.setExpositores(null);
        assertThat(errores(f)).contains("titulo", "categoria", "descripcion", "fecha", "hora", "ubicacion",
                "direccion", "organizadoresValidos").doesNotContain("expositoresValidos");
    }

    @Test
    void limitesDeOrganizadoresYExpositores() {
        EventoForm f = valido();
        f.setOrganizadores(IntStream.rangeClosed(1, 11).mapToObj(i -> "Org " + i).collect(Collectors.joining("\n")));
        f.setExpositores(IntStream.rangeClosed(1, 21).mapToObj(i -> "Exp " + i).collect(Collectors.joining("\n")));
        assertThat(errores(f)).containsExactlyInAnyOrder("organizadoresValidos", "expositoresValidos");

        f.setOrganizadores("x".repeat(101));
        f.setExpositores("y".repeat(101));
        assertThat(errores(f)).containsExactlyInAnyOrder("organizadoresValidos", "expositoresValidos");
    }

    @Test
    void seCargaDesdeUnEventoExistente() {
        Evento evento = new Evento("LAN", "LAN Party", "Desc", LocalDate.now().plusDays(3), LocalTime.NOON,
                "Valparaíso", "Calle 1", List.of("Org 1", "Org 2"),
                new ServiciosEvento(true, true, false, true), List.of(), false);

        EventoForm f = EventoForm.desde(evento);

        assertThat(f.getTitulo()).isEqualTo("LAN");
        assertThat(f.getCategoria()).isEqualTo("LAN Party");
        assertThat(f.getDescripcion()).isEqualTo("Desc");
        assertThat(f.getFecha()).isEqualTo(evento.getFecha());
        assertThat(f.getHora()).isEqualTo(LocalTime.NOON);
        assertThat(f.getUbicacion()).isEqualTo("Valparaíso");
        assertThat(f.getDireccion()).isEqualTo("Calle 1");
        assertThat(f.getOrganizadores()).isEqualTo("Org 1\nOrg 2");
        assertThat(f.getExpositores()).isEmpty();
        assertThat(f.isEstacionamiento()).isTrue();
        assertThat(f.isLocomocion()).isTrue();
        assertThat(f.isComida()).isFalse();
        assertThat(f.isAlojamiento()).isTrue();
        assertThat(f.isDestacado()).isFalse();
    }
}
