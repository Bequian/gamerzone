package com.bequian.gamerzone.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

@SpringBootTest
@AutoConfigureMockMvc
class WebSecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void contrasenasSeCifranConBCrypt() {
        String hash = passwordEncoder.encode("Clave1234");
        assertThat(hash).startsWith("$2").isNotEqualTo("Clave1234");
        assertThat(passwordEncoder.matches("Clave1234", hash)).isTrue();
        assertThat(passwordEncoder.matches("otra", hash)).isFalse();
    }

    @Test
    void sitioWebEnviaCabecerasDeSeguridad() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", Matchers.containsString("default-src 'self'")))
                .andExpect(header().string("Content-Security-Policy", Matchers.containsString("base-uri 'self'")))
                .andExpect(header().string("Content-Security-Policy", Matchers.containsString("object-src 'none'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().exists("X-Frame-Options"));
    }

    @Test
    void apiPrivadaSinTokenDevuelve401YRecursosEstaticosSonPublicos() throws Exception {
        mockMvc.perform(get("/api/admin/usuarios")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/css/styles.css")).andExpect(status().isOk());
    }

    @Test
    void enLaApiElTokenCsrfSeExigeSoloSiUnaPeticionQueModificaDatosTraeCookies() {
        MockHttpServletRequest lectura = new MockHttpServletRequest("GET", "/api/eventos");
        lectura.setCookies(new Cookie("JSESSIONID", "abc"));
        assertThat(WebSecurityConfig.requiereTokenCsrfEnApi(lectura)).isFalse();

        MockHttpServletRequest conJwt = new MockHttpServletRequest("POST", "/api/eventos");
        conJwt.addHeader("Authorization", "Bearer token");
        assertThat(WebSecurityConfig.requiereTokenCsrfEnApi(conJwt)).isFalse();

        MockHttpServletRequest sinCookies = new MockHttpServletRequest("DELETE", "/api/eventos/1");
        sinCookies.setCookies();
        assertThat(WebSecurityConfig.requiereTokenCsrfEnApi(sinCookies)).isFalse();

        HttpServletRequest arregloVacio = mock(HttpServletRequest.class);
        when(arregloVacio.getMethod()).thenReturn("PUT");
        when(arregloVacio.getCookies()).thenReturn(new Cookie[0]);
        assertThat(WebSecurityConfig.requiereTokenCsrfEnApi(arregloVacio)).isFalse();

        MockHttpServletRequest conCookie = new MockHttpServletRequest("POST", "/api/eventos");
        conCookie.setCookies(new Cookie("JSESSIONID", "abc"));
        assertThat(WebSecurityConfig.requiereTokenCsrfEnApi(conCookie)).isTrue();
    }

    @Test
    void unaPeticionALaApiConCookiesYSinTokenCsrfEsRechazada() throws Exception {
        // Simula un sitio ajeno que intenta aprovechar la cookie de sesión del navegador
        mockMvc.perform(post("/api/auth/login").cookie(new Cookie("JSESSIONID", "robada"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin\"}"))
                .andExpect(status().isForbidden());
        // Un cliente de la API (sin cookies) funciona normalmente
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin\"}"))
                .andExpect(status().isOk());
    }
}
