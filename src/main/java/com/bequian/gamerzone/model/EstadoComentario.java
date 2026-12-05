package com.bequian.gamerzone.model;

// Estado de moderación de un comentario. Solo los PUBLICADOS se muestran al público y cuentan para la valoración.
public enum EstadoComentario {

    PUBLICADO("Publicado"),
    PENDIENTE("En revisión"),
    RECHAZADO("Rechazado");

    private final String etiqueta;

    EstadoComentario(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
