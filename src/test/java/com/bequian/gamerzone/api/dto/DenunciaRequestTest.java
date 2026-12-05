package com.bequian.gamerzone.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class DenunciaRequestTest {

    private static final Validator VALIDADOR = Validation.buildDefaultValidatorFactory().getValidator();

    @ParameterizedTest
    @ValueSource(strings = {"OFENSIVO", "ILEGAL", "SPAM", "OTRO"})
    void aceptaLosMotivosDeLaLista(String motivo) {
        assertThat(VALIDADOR.validate(new DenunciaRequest(motivo))).isEmpty();
    }

    @Test
    void rechazaMotivosVaciosOInventados() {
        assertThat(VALIDADOR.validate(new DenunciaRequest(""))).isNotEmpty();
        assertThat(VALIDADOR.validate(new DenunciaRequest("NO_ME_GUSTA"))).hasSize(1);
        assertThat(VALIDADOR.validate(new DenunciaRequest(null))).hasSize(1);
    }
}
