package com.bequian.gamerzone.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.LongStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

import com.bequian.gamerzone.api.dto.MarcaRequest;
import com.bequian.gamerzone.model.EstadoMarca;
import com.bequian.gamerzone.model.Marca;
import com.bequian.gamerzone.model.SeccionPublicidad;
import com.bequian.gamerzone.model.Usuario;
import com.bequian.gamerzone.repository.EventoRepository;
import com.bequian.gamerzone.repository.MarcaRepository;
import com.bequian.gamerzone.repository.UsuarioRepository;

/**
 * Pruebas unitarias de las reglas de las marcas: dueño de cada marca, revisión previa,
 * lista blanca de secciones, eventos existentes y límites.
 */
class MarcaServiceTest {

    private MarcaRepository marcaRepository;
    private UsuarioRepository usuarioRepository;
    private EventoRepository eventoRepository;
    private MarcaService servicio;

    private final Usuario empresa = new Usuario("empresa@test.cl", "hash", "Empresa Uno", Set.of("USER", "EMPRESA"));
    private final Usuario otra = new Usuario("otra@test.cl", "hash", "Empresa Dos", Set.of("USER", "EMPRESA"));
    private final Usuario jugador = new Usuario("jugador@test.cl", "hash", "Jugador", Set.of("USER"));

    private static MarcaRequest datos(String nombre) {
        return new MarcaRequest(nombre, "Periféricos", "Teclados para competir", "10% dcto.",
                List.of("inicio", " EVENTOS "), List.of(1L));
    }

    private Marca marca(Usuario dueno, String nombre, Set<SeccionPublicidad> secciones, Set<Long> eventos) {
        return new Marca(dueno, nombre, "Rubro", "Mensaje", null, secciones, eventos);
    }

    @BeforeEach
    void preparar() {
        marcaRepository = mock(MarcaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        eventoRepository = mock(EventoRepository.class);
        servicio = new MarcaService(marcaRepository, usuarioRepository, eventoRepository, new FiltroContenido());

        when(usuarioRepository.findByUsername("empresa@test.cl")).thenReturn(Optional.of(empresa));
        when(usuarioRepository.findByUsername("jugador@test.cl")).thenReturn(Optional.of(jugador));
        when(eventoRepository.existsById(anyLong())).thenReturn(true);
        when(marcaRepository.save(any(Marca.class))).thenAnswer(i -> i.getArgument(0));
    }

    // ===== Público =====

    @Test
    void soloSePublicanLasMarcasAprobadasDeCadaSeccion() {
        Marca inicio = marca(empresa, "A", EnumSet.of(SeccionPublicidad.INICIO), Set.of());
        Marca eventos = marca(empresa, "B", EnumSet.of(SeccionPublicidad.EVENTOS), Set.of());
        when(marcaRepository.findByEstadoOrderByNombreAsc(EstadoMarca.APROBADA)).thenReturn(List.of(inicio, eventos));

        assertThat(servicio.publicadasEn(SeccionPublicidad.INICIO)).containsExactly(inicio);
        assertThat(servicio.publicadasEn(SeccionPublicidad.EVENTOS)).containsExactly(eventos);
    }

    @Test
    void enElDetalleVanPrimeroLasMarcasPresentesEnElEvento() {
        Marca publicidad = marca(empresa, "A", EnumSet.of(SeccionPublicidad.DETALLE_EVENTO), Set.of());
        Marca presente = marca(empresa, "B", EnumSet.of(SeccionPublicidad.INICIO), Set.of(5L));
        Marca ajena = marca(empresa, "C", EnumSet.of(SeccionPublicidad.INICIO), Set.of(6L));
        when(marcaRepository.findByEstadoOrderByNombreAsc(EstadoMarca.APROBADA))
                .thenReturn(List.of(publicidad, presente, ajena));

        assertThat(servicio.paraEvento(5L)).containsExactly(presente, publicidad);
    }

    // ===== EMPRESA =====

    @Test
    void creaUnaMarcaPendienteConLosDatosLimpios() {
        Marca creada = servicio.crear(" EMPRESA@test.cl ", new MarcaRequest("  HexaGear ", " Periféricos ",
                " Teclados ", "   ", List.of("INICIO"), null));

        assertThat(creada.getEmpresa()).isSameAs(empresa);
        assertThat(creada.getNombre()).isEqualTo("HexaGear");
        assertThat(creada.getOferta()).isNull();
        assertThat(creada.getEstado()).isEqualTo(EstadoMarca.PENDIENTE);
        assertThat(creada.getEventos()).isEmpty();

        Marca conOferta = servicio.crear("empresa@test.cl", datos("NovaNet"));
        assertThat(conOferta.getOferta()).isEqualTo("10% dcto.");
        assertThat(conOferta.getSecciones()).containsExactlyInAnyOrder(SeccionPublicidad.INICIO, SeccionPublicidad.EVENTOS);
    }

    @Test
    void soloLasEmpresasGestionanMarcas() {
        assertThatThrownBy(() -> servicio.crear("jugador@test.cl", datos("X")))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403");
        assertThatThrownBy(() -> servicio.deEmpresa("nadie@test.cl"))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403");
        assertThatThrownBy(() -> servicio.deEmpresa(null)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void unaEmpresaNoPuedeVerNiModificarMarcasDeOtra() {
        Marca ajena = marca(otra, "Ajena", EnumSet.of(SeccionPublicidad.INICIO), Set.of());
        when(marcaRepository.findById(10L)).thenReturn(Optional.of(ajena));

        assertThatThrownBy(() -> servicio.obtenerPropia(10L, "empresa@test.cl"))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("404");
        assertThatThrownBy(() -> servicio.actualizar(10L, "empresa@test.cl", datos("Cambio")))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> servicio.eliminarPropia(10L, "empresa@test.cl"))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> servicio.obtenerPropia(99L, "empresa@test.cl"))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void editarYEliminarLasMarcasPropias() {
        Marca propia = marca(empresa, "Propia", EnumSet.of(SeccionPublicidad.INICIO), Set.of());
        propia.aprobar();
        when(marcaRepository.findById(11L)).thenReturn(Optional.of(propia));
        when(marcaRepository.findByEmpresaOrderByNombreAsc(empresa)).thenReturn(List.of(propia));

        assertThat(servicio.deEmpresa("empresa@test.cl")).containsExactly(propia);
        Marca editada = servicio.actualizar(11L, "empresa@test.cl", datos("Propia 2"));
        assertThat(editada.getNombre()).isEqualTo("Propia 2");
        assertThat(editada.getEstado()).isEqualTo(EstadoMarca.PENDIENTE);   // vuelve a revisión

        servicio.eliminarPropia(11L, "empresa@test.cl");
        verify(marcaRepository).delete(propia);
    }

    @Test
    void cadaEmpresaTieneUnMaximoDeMarcas() {
        when(marcaRepository.countByEmpresa(empresa)).thenReturn((long) MarcaService.MAX_MARCAS_POR_EMPRESA);
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl", datos("Once")))
                .isInstanceOf(ValidacionException.class).hasMessage("Puedes registrar hasta 10 marcas");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void nombreRubroYMensajeSonObligatorios(String vacio) {
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest(vacio, "R", "M", null, List.of("INICIO"), List.of())))
                .isInstanceOf(ValidacionException.class).hasMessage("El nombre de la marca es obligatorio");
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", vacio, "M", null, List.of("INICIO"), List.of())))
                .isInstanceOf(ValidacionException.class).hasMessage("El rubro es obligatorio");
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", vacio, null, List.of("INICIO"), List.of())))
                .isInstanceOf(ValidacionException.class).hasMessage("El mensaje publicitario es obligatorio");
    }

    @Test
    void seRespetanLosLargosMaximos() {
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("x".repeat(61), "R", "M", null, List.of("INICIO"), List.of())))
                .isInstanceOf(ValidacionException.class).hasMessage("El nombre de la marca no puede superar los 60 caracteres");
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "m".repeat(201), null, List.of("INICIO"), List.of())))
                .isInstanceOf(ValidacionException.class).hasMessage("El mensaje publicitario no puede superar los 200 caracteres");
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "M", "o".repeat(81), List.of("INICIO"), List.of())))
                .isInstanceOf(ValidacionException.class).hasMessage("La oferta no puede superar los 80 caracteres");
    }

    @Test
    void lasSeccionesDebenSerDeLaListaBlanca() {
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "M", null, List.of("ADMIN"), List.of())))
                .isInstanceOf(ValidacionException.class).hasMessage("Sección no permitida");
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "M", null, Arrays.asList((String) null), List.of())))
                .isInstanceOf(ValidacionException.class).hasMessage("Sección no permitida");
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "M", null, null, List.of())))
                .isInstanceOf(ValidacionException.class)
                .hasMessage("Elige al menos una sección donde mostrar la publicidad");
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "M", null, List.of(), List.of())))
                .isInstanceOf(ValidacionException.class);
    }

    @Test
    void losEventosDebenExistirYTienenUnLimite() {
        when(eventoRepository.existsById(404L)).thenReturn(false);
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "M", null, List.of("INICIO"), List.of(404L))))
                .isInstanceOf(ValidacionException.class).hasMessage("Evento no válido");
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "M", null, List.of("INICIO"), Arrays.asList((Long) null))))
                .isInstanceOf(ValidacionException.class).hasMessage("Evento no válido");

        List<Long> muchos = new ArrayList<>(LongStream.rangeClosed(1, 21).boxed().toList());
        assertThatThrownBy(() -> servicio.crear("empresa@test.cl",
                new MarcaRequest("N", "R", "M", null, List.of("INICIO"), muchos)))
                .isInstanceOf(ValidacionException.class).hasMessage("Puedes indicar hasta 20 eventos");
    }

    // ===== ADMIN =====

    @Test
    void listarPorEstadoYResumen() {
        Marca pendiente = marca(empresa, "P", EnumSet.of(SeccionPublicidad.INICIO), Set.of());
        when(marcaRepository.findByEstadoOrderByNombreAsc(EstadoMarca.PENDIENTE)).thenReturn(List.of(pendiente));
        when(marcaRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(pendiente));
        when(marcaRepository.countByEstado(EstadoMarca.PENDIENTE)).thenReturn(1L);
        when(marcaRepository.countByEstado(EstadoMarca.APROBADA)).thenReturn(4L);

        assertThat(servicio.listar(null)).containsExactly(pendiente);
        assertThat(servicio.listar(" todas ")).containsExactly(pendiente);
        assertThat(servicio.listar("aprobada")).isEmpty();
        assertThat(servicio.resumen()).containsEntry("PENDIENTE", 1L).containsEntry("APROBADA", 4L)
                .containsEntry("RECHAZADA", 0L);
        assertThat(servicio.porRevisar()).isEqualTo(1);
        assertThat(MarcaService.normalizarFiltro("  ")).isEqualTo("PENDIENTE");
        assertThatThrownBy(() -> MarcaService.normalizarFiltro("BORRADAS"))
                .isInstanceOf(ValidacionException.class).hasMessage("Filtro no válido");
    }

    @Test
    void elFiltroAutomaticoAvisaAlRevisor() {
        Marca limpia = marca(empresa, "Limpia", EnumSet.of(SeccionPublicidad.INICIO), Set.of());
        Marca conEnlace = new Marca(empresa, "Enlace", "Rubro", "Compra en http://sitio-falso.com", "Oferta",
                EnumSet.of(SeccionPublicidad.INICIO), Set.of());

        assertThat(servicio.alertas(List.of(limpia, conEnlace))).hasSize(1)
                .containsValue(FiltroContenido.MOTIVO_ENLACE);
    }

    @Test
    void aprobarRechazarYEliminar() {
        Marca m = marca(empresa, "M", EnumSet.of(SeccionPublicidad.INICIO), Set.of());
        when(marcaRepository.findById(20L)).thenReturn(Optional.of(m));

        assertThat(servicio.aprobar(20L).getEstado()).isEqualTo(EstadoMarca.APROBADA);
        assertThat(servicio.rechazar(20L, null).getMotivoRechazo()).isEqualTo("No cumple las políticas de publicidad");
        assertThat(servicio.rechazar(20L, "  ").getMotivoRechazo()).isEqualTo("No cumple las políticas de publicidad");
        assertThat(servicio.rechazar(20L, " Engañosa ").getMotivoRechazo()).isEqualTo("Engañosa");
        assertThatThrownBy(() -> servicio.rechazar(20L, "x".repeat(201)))
                .isInstanceOf(ValidacionException.class).hasMessage("El motivo no puede superar los 200 caracteres");

        servicio.eliminar(20L);
        verify(marcaRepository).delete(m);
        assertThatThrownBy(() -> servicio.aprobar(21L)).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }
}
