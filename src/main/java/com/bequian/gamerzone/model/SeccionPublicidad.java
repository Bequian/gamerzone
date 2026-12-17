package com.bequian.gamerzone.model;

// Secciones del sitio donde una empresa puede mostrar la publicidad de su marca (lista blanca)
public enum SeccionPublicidad {
    INICIO("Página de inicio"),
    EVENTOS("Búsqueda de eventos"),
    DETALLE_EVENTO("Detalle de cada evento");

    private final String etiqueta;

    SeccionPublicidad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
