package com.bequian.gamerzone.model;

// Motivos permitidos al denunciar un comentario (lista cerrada: no se acepta texto libre)
public enum MotivoDenuncia {

    OFENSIVO("Lenguaje ofensivo o discriminatorio"),
    ILEGAL("Contenido ilegal"),
    SPAM("Spam o publicidad"),
    OTRO("Otro motivo");

    private final String descripcion;

    MotivoDenuncia(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
