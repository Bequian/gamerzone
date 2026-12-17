package com.bequian.gamerzone.api.dto;

import java.util.List;

import com.bequian.gamerzone.model.Marca;

// Marca tal como la devuelve la API: muestra el nombre de la empresa, nunca su correo
public record MarcaResponse(
        Long id,
        String nombre,
        String rubro,
        String mensaje,
        String oferta,
        String empresa,
        List<String> secciones,
        List<Long> eventos,
        String estado,
        String motivoRechazo) {

    public static MarcaResponse desde(Marca marca) {
        return new MarcaResponse(marca.getId(), marca.getNombre(), marca.getRubro(), marca.getMensaje(),
                marca.getOferta(), marca.getEmpresa().getNombre(),
                marca.getSecciones().stream().map(Enum::name).sorted().toList(),
                marca.getEventos().stream().sorted().toList(),
                marca.getEstado().name(), marca.getMotivoRechazo());
    }
}
