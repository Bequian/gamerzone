package com.bequian.gamerzone.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.bequian.gamerzone.DatosPrueba;
import com.bequian.gamerzone.model.EstadoMarca;
import com.bequian.gamerzone.model.Marca;
import com.bequian.gamerzone.model.SeccionPublicidad;
import com.bequian.gamerzone.model.Usuario;
import com.bequian.gamerzone.service.EventoService;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class MarcaRepositoryTest {

    @Autowired
    private MarcaRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void buscaPorEmpresaYEstadoYQuitaEventosEliminados() {
        Usuario empresa = usuarioRepository.save(new Usuario(DatosPrueba.correoUnico("repo-marca"), "hash",
                "Empresa Repo", Set.of("USER", "EMPRESA")));
        Long evento = eventoService.crear(DatosPrueba.eventoRequest("Evento repo marcas")).getId();
        long pendientesAntes = repository.countByEstado(EstadoMarca.PENDIENTE);

        Marca b = repository.save(new Marca(empresa, "Beta", "Rubro", "Mensaje", null,
                EnumSet.of(SeccionPublicidad.INICIO), Set.of(evento)));
        Marca a = repository.save(new Marca(empresa, "Alfa", "Rubro", "Mensaje", null,
                EnumSet.of(SeccionPublicidad.EVENTOS), Set.of()));

        assertThat(repository.findByEmpresaOrderByNombreAsc(empresa)).containsExactly(a, b);
        assertThat(repository.countByEmpresa(empresa)).isEqualTo(2);
        assertThat(repository.countByEstado(EstadoMarca.PENDIENTE)).isEqualTo(pendientesAntes + 2);
        assertThat(repository.findByEstadoOrderByNombreAsc(EstadoMarca.PENDIENTE)).contains(a, b);
        assertThat(repository.findAllByOrderByNombreAsc()).contains(a, b);

        entityManager.flush();
        repository.quitarEvento(evento);
        entityManager.clear();
        assertThat(repository.findById(b.getId()).orElseThrow().getEventos()).isEmpty();
    }
}
