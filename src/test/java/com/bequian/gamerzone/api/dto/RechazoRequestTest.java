package com.bequian.gamerzone.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class RechazoRequestTest {

    private static final Validator VALIDADOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void elMotivoEsOpcionalPeroConLargoMaximo() {
        assertThat(VALIDADOR.validate(new RechazoRequest(null))).isEmpty();
        assertThat(VALIDADOR.validate(new RechazoRequest("Lenguaje ofensivo"))).isEmpty();
        assertThat(VALIDADOR.validate(new RechazoRequest("x".repeat(201)))).hasSize(1);
    }
}
