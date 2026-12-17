package com.bequian.gamerzone.model;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Marca que una empresa publica en el sitio: su publicidad se muestra en las secciones
 * que elige y se indica en qué eventos estará presente.
 */
@Entity
@Table(name = "marca")
public class Marca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Usuario con rol EMPRESA dueño de la marca
    @ManyToOne(optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Usuario empresa;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 40)
    private String rubro;

    @Column(nullable = false, length = 200)
    private String mensaje;

    @Column(length = 80)
    private String oferta;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "marca_seccion", joinColumns = @JoinColumn(name = "marca_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "seccion", nullable = false, length = 20)
    private Set<SeccionPublicidad> secciones = EnumSet.noneOf(SeccionPublicidad.class);

    // Eventos en los que la marca estará presente
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "marca_evento", joinColumns = @JoinColumn(name = "marca_id"))
    @Column(name = "evento_id", nullable = false)
    private Set<Long> eventos = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoMarca estado = EstadoMarca.PENDIENTE;

    @Column(length = 200)
    private String motivoRechazo;

    @Column(nullable = false)
    private LocalDateTime actualizada;

    protected Marca() {
    }

    public Marca(Usuario empresa, String nombre, String rubro, String mensaje, String oferta,
                 Set<SeccionPublicidad> secciones, Set<Long> eventos) {
        this.empresa = empresa;
        asignar(nombre, rubro, mensaje, oferta, secciones, eventos);
    }

    /** Cambia los datos; la marca vuelve a revisión para que un administrador apruebe el nuevo contenido. */
    public void actualizar(String nombre, String rubro, String mensaje, String oferta,
                           Set<SeccionPublicidad> secciones, Set<Long> eventos) {
        asignar(nombre, rubro, mensaje, oferta, secciones, eventos);
    }

    // Privado: el constructor no llama a métodos que una subclase (o un proxy de Hibernate) pueda sobrescribir
    private void asignar(String nombre, String rubro, String mensaje, String oferta,
                         Set<SeccionPublicidad> secciones, Set<Long> eventos) {
        this.nombre = nombre;
        this.rubro = rubro;
        this.mensaje = mensaje;
        this.oferta = oferta;
        this.secciones.clear();
        this.secciones.addAll(secciones);
        this.eventos.clear();
        this.eventos.addAll(eventos);
        this.estado = EstadoMarca.PENDIENTE;
        this.motivoRechazo = null;
        this.actualizada = LocalDateTime.now();
    }

    public void aprobar() {
        this.estado = EstadoMarca.APROBADA;
        this.motivoRechazo = null;
    }

    public void rechazar(String motivo) {
        this.estado = EstadoMarca.RECHAZADA;
        this.motivoRechazo = motivo;
    }

    public boolean publicada() {
        return estado == EstadoMarca.APROBADA;
    }

    public boolean muestraEn(SeccionPublicidad seccion) {
        return secciones.contains(seccion);
    }

    public boolean presenteEn(Long eventoId) {
        return eventos.contains(eventoId);
    }

    public Long getId() { return id; }
    public Usuario getEmpresa() { return empresa; }
    public String getNombre() { return nombre; }
    public String getRubro() { return rubro; }
    public String getMensaje() { return mensaje; }
    public String getOferta() { return oferta; }
    public Set<SeccionPublicidad> getSecciones() { return secciones; }
    public Set<Long> getEventos() { return eventos; }
    public EstadoMarca getEstado() { return estado; }
    public String getMotivoRechazo() { return motivoRechazo; }
    public LocalDateTime getActualizada() { return actualizada; }
}
