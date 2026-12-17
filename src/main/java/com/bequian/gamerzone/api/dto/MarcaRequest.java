package com.bequian.gamerzone.api.dto;

import java.util.List;

/**
 * Datos de una marca (API y formulario web). Las reglas (largos, secciones permitidas,
 * eventos existentes) las valida MarcaService, igual para la web y la API.
 */
public record MarcaRequest(
        String nombre,
        String rubro,
        String mensaje,
        String oferta,
        List<String> secciones,
        List<Long> eventos) {
}
