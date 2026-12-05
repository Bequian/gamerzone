package com.bequian.gamerzone.model;

import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.Column;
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
import jakarta.persistence.UniqueConstraint;

// Comentario y valoración (1 a 5 estrellas) de un usuario sobre un evento.
// La restricción UNIQUE asegura un solo comentario por usuario y evento (no se puede inflar la nota).
// Cada comentario tiene un estado de moderación: solo los PUBLICADOS se muestran al público.
@Entity
@Table(name = "comentario",
       uniqueConstraints = @UniqueConstraint(name = "uk_comentario_evento_usuario",
                                             columnNames = {"evento_id", "usuario_id"}))
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 500)
    private String texto;

    @Column(nullable = false)
    private int valoracion;

    @Column(nullable = false)
    private LocalDateTime fecha;

    // DEFAULT 'PUBLICADO': los comentarios que ya existían en la BD quedan publicados al agregar la columna
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'PUBLICADO'")
    @Column(nullable = false, length = 20)
    private EstadoComentario estado = EstadoComentario.PUBLICADO;

    // Motivo por el que quedó en revisión o fue rechazado (lo ve el autor y el moderador)
    @Column(name = "motivo_moderacion", length = 200)
    private String motivoModeracion;

    protected Comentario() {
    }

    public Comentario(Evento evento, Usuario usuario, String texto, int valoracion) {
        this.evento = evento;
        this.usuario = usuario;
        this.texto = texto;
        this.valoracion = valoracion;
        this.fecha = LocalDateTime.now();
    }

    // Si el usuario vuelve a comentar el mismo evento, se actualiza su comentario
    public void actualizar(String texto, int valoracion) {
        this.texto = texto;
        this.valoracion = valoracion;
        this.fecha = LocalDateTime.now();
    }

    // ===== Moderación =====

    public void publicar() {
        this.estado = EstadoComentario.PUBLICADO;
        this.motivoModeracion = null;
    }

    public void enviarARevision(String motivo) {
        this.estado = EstadoComentario.PENDIENTE;
        this.motivoModeracion = motivo;
    }

    public void rechazar(String motivo) {
        this.estado = EstadoComentario.RECHAZADO;
        this.motivoModeracion = motivo;
    }

    public boolean isPublicado() {
        return estado == EstadoComentario.PUBLICADO;
    }

    public Long getId() { return id; }
    public Evento getEvento() { return evento; }
    public Usuario getUsuario() { return usuario; }
    public String getTexto() { return texto; }
    public int getValoracion() { return valoracion; }
    public LocalDateTime getFecha() { return fecha; }
    public EstadoComentario getEstado() { return estado; }
    public String getMotivoModeracion() { return motivoModeracion; }
}
