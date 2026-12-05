package com.bequian.gamerzone.model;

import java.time.LocalDateTime;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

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

// Denuncia de un usuario sobre un comentario. La restricción UNIQUE impide que un mismo usuario
// denuncie varias veces el mismo comentario (no se puede ocultar un comentario "a punta de denuncias").
@Entity
@Table(name = "denuncia_comentario",
       uniqueConstraints = @UniqueConstraint(name = "uk_denuncia_comentario_usuario",
                                             columnNames = {"comentario_id", "usuario_id"}))
public class DenunciaComentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ON DELETE CASCADE: si se elimina el comentario o el usuario, sus denuncias se eliminan en la BD
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comentario_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Comentario comentario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MotivoDenuncia motivo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    protected DenunciaComentario() {
    }

    public DenunciaComentario(Comentario comentario, Usuario usuario, MotivoDenuncia motivo) {
        this.comentario = comentario;
        this.usuario = usuario;
        this.motivo = motivo;
        this.fecha = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Comentario getComentario() { return comentario; }
    public Usuario getUsuario() { return usuario; }
    public MotivoDenuncia getMotivo() { return motivo; }
    public LocalDateTime getFecha() { return fecha; }
}
