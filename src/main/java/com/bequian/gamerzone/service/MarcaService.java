package com.bequian.gamerzone.service;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
 * Marcas de las empresas y su publicidad.
 * - Una EMPRESA solo ve y modifica sus propias marcas (se valida el dueño en cada operación).
 * - Toda marca nueva o editada queda PENDIENTE: solo se publica cuando un ADMIN la aprueba.
 * - Las reglas se validan aquí, igual para la web y la API.
 */
@Service
public class MarcaService {

    public static final String FILTRO_TODAS = "TODAS";
    public static final int MAX_MARCAS_POR_EMPRESA = 10;
    public static final int MAX_EVENTOS_POR_MARCA = 20;

    private final MarcaRepository marcaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EventoRepository eventoRepository;
    private final FiltroContenido filtroContenido;

    public MarcaService(MarcaRepository marcaRepository, UsuarioRepository usuarioRepository,
                        EventoRepository eventoRepository, FiltroContenido filtroContenido) {
        this.marcaRepository = marcaRepository;
        this.usuarioRepository = usuarioRepository;
        this.eventoRepository = eventoRepository;
        this.filtroContenido = filtroContenido;
    }

    // ===== Público =====

    /** Marcas aprobadas que eligieron mostrarse en esa sección del sitio. */
    @Transactional(readOnly = true)
    public List<Marca> publicadasEn(SeccionPublicidad seccion) {
        return marcaRepository.findByEstadoOrderByNombreAsc(EstadoMarca.APROBADA).stream()
                .filter(m -> m.muestraEn(seccion))
                .toList();
    }

    /** Detalle de un evento: primero las marcas presentes en él y luego las que se anuncian en todos los detalles. */
    @Transactional(readOnly = true)
    public List<Marca> paraEvento(Long eventoId) {
        return marcaRepository.findByEstadoOrderByNombreAsc(EstadoMarca.APROBADA).stream()
                .filter(m -> m.presenteEn(eventoId) || m.muestraEn(SeccionPublicidad.DETALLE_EVENTO))
                .sorted(Comparator.comparing((Marca m) -> !m.presenteEn(eventoId)))
                .toList();
    }

    // ===== EMPRESA: sus propias marcas =====

    @Transactional(readOnly = true)
    public List<Marca> deEmpresa(String username) {
        return marcaRepository.findByEmpresaOrderByNombreAsc(empresa(username));
    }

    /** Marca de la empresa; si no existe o es de otra empresa responde 404 (no revela que existe). */
    @Transactional(readOnly = true)
    public Marca obtenerPropia(Long id, String username) {
        return marcaRepository.findById(id)
                .filter(m -> m.getEmpresa().getUsername().equalsIgnoreCase(normalizar(username)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Marca no encontrada"));
    }

    @Transactional
    public Marca crear(String username, MarcaRequest datos) {
        Usuario empresa = empresa(username);
        if (marcaRepository.countByEmpresa(empresa) >= MAX_MARCAS_POR_EMPRESA) {
            throw new ValidacionException("Puedes registrar hasta " + MAX_MARCAS_POR_EMPRESA + " marcas");
        }
        validarTextos(datos);
        return marcaRepository.save(new Marca(empresa, datos.nombre().trim(), datos.rubro().trim(),
                datos.mensaje().trim(), oferta(datos.oferta()), secciones(datos.secciones()), eventos(datos.eventos())));
    }

    @Transactional
    public Marca actualizar(Long id, String username, MarcaRequest datos) {
        Marca marca = obtenerPropia(id, username);
        validarTextos(datos);
        marca.actualizar(datos.nombre().trim(), datos.rubro().trim(), datos.mensaje().trim(),
                oferta(datos.oferta()), secciones(datos.secciones()), eventos(datos.eventos()));
        return marcaRepository.save(marca);
    }

    @Transactional
    public void eliminarPropia(Long id, String username) {
        marcaRepository.delete(obtenerPropia(id, username));
    }

    // ===== ADMIN: revisión de la publicidad =====

    /** filtro: PENDIENTE (por defecto), APROBADA, RECHAZADA o TODAS. */
    @Transactional(readOnly = true)
    public List<Marca> listar(String filtro) {
        String estado = normalizarFiltro(filtro);
        if (FILTRO_TODAS.equals(estado)) {
            return marcaRepository.findAllByOrderByNombreAsc();
        }
        return marcaRepository.findByEstadoOrderByNombreAsc(EstadoMarca.valueOf(estado));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> resumen() {
        Map<String, Long> resumen = new LinkedHashMap<>();
        for (EstadoMarca estado : EstadoMarca.values()) {
            resumen.put(estado.name(), marcaRepository.countByEstado(estado));
        }
        return resumen;
    }

    @Transactional(readOnly = true)
    public long porRevisar() {
        return marcaRepository.countByEstado(EstadoMarca.PENDIENTE);
    }

    /** Advertencias del filtro automático (lenguaje ofensivo, contenido ilegal o enlaces) para el revisor. */
    public Map<Long, String> alertas(List<Marca> marcas) {
        Map<Long, String> alertas = new LinkedHashMap<>();
        for (Marca marca : marcas) {
            String texto = marca.getNombre() + " " + marca.getRubro() + " " + marca.getMensaje() + " "
                    + (marca.getOferta() == null ? "" : marca.getOferta());
            filtroContenido.revisar(texto).ifPresent(motivo -> alertas.put(marca.getId(), motivo));
        }
        return alertas;
    }

    @Transactional
    public Marca aprobar(Long id) {
        Marca marca = obtener(id);
        marca.aprobar();
        return marcaRepository.save(marca);
    }

    @Transactional
    public Marca rechazar(Long id, String motivo) {
        String limpio = motivo == null || motivo.isBlank() ? "No cumple las políticas de publicidad" : motivo.trim();
        if (limpio.length() > 200) {
            throw new ValidacionException("El motivo no puede superar los 200 caracteres");
        }
        Marca marca = obtener(id);
        marca.rechazar(limpio);
        return marcaRepository.save(marca);
    }

    @Transactional
    public void eliminar(Long id) {
        marcaRepository.delete(obtener(id));
    }

    public static String normalizarFiltro(String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return EstadoMarca.PENDIENTE.name();
        }
        String limpio = filtro.trim().toUpperCase(Locale.ROOT);
        if (FILTRO_TODAS.equals(limpio)) {
            return limpio;
        }
        try {
            return EstadoMarca.valueOf(limpio).name();
        } catch (IllegalArgumentException e) {
            throw new ValidacionException("Filtro no válido");
        }
    }

    // ===== Validaciones =====

    private Marca obtener(Long id) {
        return marcaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Marca no encontrada"));
    }

    private Usuario empresa(String username) {
        return usuarioRepository.findByUsername(normalizar(username))
                .filter(u -> u.getRoles().contains(GestionUsuarioService.ROL_EMPRESA))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo las empresas gestionan marcas"));
    }

    private static void validarTextos(MarcaRequest d) {
        texto(d.nombre(), "El nombre de la marca", 60);
        texto(d.rubro(), "El rubro", 40);
        texto(d.mensaje(), "El mensaje publicitario", 200);
        if (d.oferta() != null && d.oferta().trim().length() > 80) {
            throw new ValidacionException("La oferta no puede superar los 80 caracteres");
        }
    }

    private static void texto(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new ValidacionException(campo + " es obligatorio");
        }
        if (valor.trim().length() > maximo) {
            throw new ValidacionException(campo + " no puede superar los " + maximo + " caracteres");
        }
    }

    private static String oferta(String oferta) {
        return oferta == null || oferta.isBlank() ? null : oferta.trim();
    }

    // Lista blanca de secciones: cualquier otro valor se rechaza
    private static Set<SeccionPublicidad> secciones(List<String> secciones) {
        Set<SeccionPublicidad> resultado = EnumSet.noneOf(SeccionPublicidad.class);
        if (secciones != null) {
            for (String seccion : secciones) {
                try {
                    resultado.add(SeccionPublicidad.valueOf(seccion == null ? "" : seccion.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    throw new ValidacionException("Sección no permitida");
                }
            }
        }
        if (resultado.isEmpty()) {
            throw new ValidacionException("Elige al menos una sección donde mostrar la publicidad");
        }
        return resultado;
    }

    // Solo eventos que existen
    private Set<Long> eventos(List<Long> eventos) {
        Set<Long> resultado = new LinkedHashSet<>();
        if (eventos != null) {
            for (Long evento : eventos) {
                if (evento == null || !eventoRepository.existsById(evento)) {
                    throw new ValidacionException("Evento no válido");
                }
                resultado.add(evento);
            }
        }
        if (resultado.size() > MAX_EVENTOS_POR_MARCA) {
            throw new ValidacionException("Puedes indicar hasta " + MAX_EVENTOS_POR_MARCA + " eventos");
        }
        return resultado;
    }

    private static String normalizar(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
    }
}
