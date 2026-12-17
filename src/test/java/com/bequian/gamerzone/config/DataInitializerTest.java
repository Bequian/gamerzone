package com.bequian.gamerzone.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.bequian.gamerzone.model.Marca;
import com.bequian.gamerzone.model.Usuario;
import com.bequian.gamerzone.repository.EventoRepository;
import com.bequian.gamerzone.repository.MarcaRepository;
import com.bequian.gamerzone.repository.UsuarioRepository;

@SpringBootTest
class DataInitializerTest {

    @Autowired
    private DataInitializer dataInitializer;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MarcaRepository marcaRepository;

    @Test
    void creaLosUsuariosBaseConContrasenaCifradaYSusRoles() {
        Usuario admin = usuarioRepository.findByUsername("admin").orElseThrow();
        assertThat(admin.getRoles()).containsExactlyInAnyOrder("USER", "ADMIN");
        assertThat(admin.getPassword()).isNotEqualTo("test-admin");   // nunca en texto plano
        assertThat(passwordEncoder.matches("test-admin", admin.getPassword())).isTrue();
        assertThat(usuarioRepository.findByUsername("organizador").orElseThrow().getRoles()).contains("ORGANIZADOR");
    }

    @Test
    void ejecutarloDeNuevoNoDuplicaUsuariosNiEventos() {
        long usuarios = usuarioRepository.count();
        long eventos = eventoRepository.count();

        dataInitializer.run();

        assertThat(usuarioRepository.count()).isEqualTo(usuarios);
        assertThat(eventoRepository.count()).isEqualTo(eventos);
        assertThat(passwordEncoder.matches("test-user",
                usuarioRepository.findByUsername("user").orElseThrow().getPassword())).isTrue();
    }

    @Test
    void creaLaEmpresaBaseYSusMarcasAprobadas() {
        Usuario empresa = usuarioRepository.findByUsername("empresa").orElseThrow();
        assertThat(empresa.getRoles()).containsExactlyInAnyOrder("USER", "EMPRESA");
        assertThat(passwordEncoder.matches("test-emp", empresa.getPassword())).isTrue();

        List<Marca> marcas = marcaRepository.findByEmpresaOrderByNombreAsc(empresa);
        assertThat(marcas).extracting(Marca::getNombre).contains("HexaGear", "PixelFuel", "NovaNet", "Arcadia");
        assertThat(marcas).allMatch(Marca::publicada);
        assertThat(marcas).filteredOn(m -> m.getNombre().equals("HexaGear")).singleElement()
                .satisfies(m -> assertThat(m.getEventos()).isNotEmpty());

        long antes = marcaRepository.count();
        dataInitializer.run();
        assertThat(marcaRepository.count()).isEqualTo(antes);   // no se duplican
    }

    @Test
    void sinContrasenaDefinidaNoSeCreaElUsuarioBaseNiSusMarcas() {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        EventoRepository eventos = mock(EventoRepository.class);
        MarcaRepository marcas = mock(MarcaRepository.class);
        DataInitializer inicializador = new DataInitializer(usuarios, eventos, marcas, passwordEncoder);
        ReflectionTestUtils.setField(inicializador, "userPassword", "");
        ReflectionTestUtils.setField(inicializador, "adminPassword", "   ");
        ReflectionTestUtils.setField(inicializador, "organizadorPassword", null);
        ReflectionTestUtils.setField(inicializador, "empresaPassword", "");
        when(eventos.count()).thenReturn(1L);

        inicializador.run();

        verify(usuarios, never()).save(any(Usuario.class));
        verify(marcas, never()).saveAll(any());
    }
}
