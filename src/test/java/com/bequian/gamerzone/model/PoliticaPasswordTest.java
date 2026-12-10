package com.bequian.gamerzone.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

// Política de contraseñas única para registro, API y panel de administración
class PoliticaPasswordTest {

    @ParameterizedTest
    @ValueSource(strings = {"Clave123", "abc12345", "1234567a", "Ñandú2026x"})
    void aceptaContrasenasConLetraNumeroYLargoValido(String password) {
        assertThat(PoliticaPassword.esValida(password)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"corta1", "solamenteletras", "12345678", "        "})
    void rechazaContrasenasDebiles(String password) {
        assertThat(PoliticaPassword.esValida(password)).isFalse();
    }

    @Test
    void respetaLosLimitesDe8Y72Caracteres() {
        assertThat(PoliticaPassword.esValida("a1" + "b".repeat(5))).isFalse();    // 7
        assertThat(PoliticaPassword.esValida("a1" + "b".repeat(6))).isTrue();     // 8
        assertThat(PoliticaPassword.esValida("a1" + "b".repeat(70))).isTrue();    // 72 (límite de BCrypt)
        assertThat(PoliticaPassword.esValida("a1" + "b".repeat(71))).isFalse();   // 73
    }

    @Test
    void losMensajesUsanLosMismosLimitesQueLasConstantes() {
        String limites = PoliticaPassword.LARGO_MINIMO + " y " + PoliticaPassword.LARGO_MAXIMO;
        assertThat(PoliticaPassword.MENSAJE_LARGO).contains(limites);
        assertThat(PoliticaPassword.MENSAJE_COMPLETO).contains(limites).contains("una letra y un número");
    }

    @Test
    void esUnaClaseDeUtilidadNoInstanciable() throws Exception {
        assertThat(Modifier.isFinal(PoliticaPassword.class.getModifiers())).isTrue();
        Constructor<PoliticaPassword> constructor = PoliticaPassword.class.getDeclaredConstructor();
        assertThat(Modifier.isPrivate(constructor.getModifiers())).isTrue();
        constructor.setAccessible(true);
        assertThat(constructor.newInstance()).isNotNull();
    }
}
