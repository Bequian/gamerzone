package com.bequian.gamerzone.model;

import java.util.ArrayList;
import java.util.List;

import com.bequian.gamerzone.api.dto.MarcaRequest;

// Datos del formulario web de una marca. Las validaciones las hace MarcaService (igual para la web y la API).
public class MarcaForm {

    private String nombre;
    private String rubro;
    private String mensaje;
    private String oferta;
    private List<String> secciones = new ArrayList<>();
    private List<Long> eventos = new ArrayList<>();

    public static MarcaForm desde(Marca marca) {
        MarcaForm form = new MarcaForm();
        form.setNombre(marca.getNombre());
        form.setRubro(marca.getRubro());
        form.setMensaje(marca.getMensaje());
        form.setOferta(marca.getOferta());
        form.setSecciones(marca.getSecciones().stream().map(Enum::name).toList());
        form.setEventos(new ArrayList<>(marca.getEventos()));
        return form;
    }

    public MarcaRequest aRequest() {
        return new MarcaRequest(nombre, rubro, mensaje, oferta, secciones, eventos);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getRubro() { return rubro; }
    public void setRubro(String rubro) { this.rubro = rubro; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public String getOferta() { return oferta; }
    public void setOferta(String oferta) { this.oferta = oferta; }

    public List<String> getSecciones() { return secciones; }
    public void setSecciones(List<String> secciones) { this.secciones = secciones == null ? new ArrayList<>() : secciones; }

    public List<Long> getEventos() { return eventos; }
    public void setEventos(List<Long> eventos) { this.eventos = eventos == null ? new ArrayList<>() : eventos; }
}
