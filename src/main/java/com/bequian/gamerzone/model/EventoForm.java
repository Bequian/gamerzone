package com.bequian.gamerzone.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import com.bequian.gamerzone.api.dto.EventoRequest;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Formulario web para crear o editar un evento. Tiene las mismas reglas que EventoRequest (API),
 * con mensajes en español. Organizadores y expositores se escriben uno por línea.
 */
public class EventoForm {

    public static final int MAX_ORGANIZADORES = 10;
    public static final int MAX_EXPOSITORES = 20;
    private static final int MAX_NOMBRE = 100;

    @NotBlank(message = "Ingresa el título")
    @Size(max = 100, message = "El título no puede superar los 100 caracteres")
    private String titulo;

    @NotBlank(message = "Ingresa la categoría")
    @Size(max = 40, message = "La categoría no puede superar los 40 caracteres")
    private String categoria;

    @NotBlank(message = "Ingresa la descripción")
    @Size(max = 1000, message = "La descripción no puede superar los 1000 caracteres")
    private String descripcion;

    @NotNull(message = "Ingresa la fecha")
    @FutureOrPresent(message = "La fecha no puede estar en el pasado")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Ingresa la hora")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime hora;

    @NotBlank(message = "Ingresa la ciudad o comuna")
    @Size(max = 60, message = "La ubicación no puede superar los 60 caracteres")
    private String ubicacion;

    @NotBlank(message = "Ingresa la dirección")
    @Size(max = 200, message = "La dirección no puede superar los 200 caracteres")
    private String direccion;

    private String organizadores = "";
    private String expositores = "";

    private boolean estacionamiento;
    private boolean locomocion;
    private boolean comida;
    private boolean alojamiento;
    private boolean destacado;

    public static EventoForm desde(Evento evento) {
        EventoForm form = new EventoForm();
        form.setTitulo(evento.getTitulo());
        form.setCategoria(evento.getCategoria());
        form.setDescripcion(evento.getDescripcion());
        form.setFecha(evento.getFecha());
        form.setHora(evento.getHora());
        form.setUbicacion(evento.getUbicacion());
        form.setDireccion(evento.getDireccion());
        form.setOrganizadores(String.join("\n", evento.getOrganizadores()));
        form.setExpositores(String.join("\n", evento.getExpositores()));
        ServiciosEvento s = evento.getServicios();
        form.setEstacionamiento(s.estacionamiento());
        form.setLocomocion(s.locomocion());
        form.setComida(s.comida());
        form.setAlojamiento(s.alojamiento());
        form.setDestacado(evento.isDestacado());
        return form;
    }

    /** Datos ya validados, en el formato que usa EventoService (el mismo de la API). */
    public EventoRequest aRequest() {
        return new EventoRequest(titulo, categoria, descripcion, fecha, hora, ubicacion, direccion,
                lineas(organizadores), lineas(expositores),
                new ServiciosEvento(estacionamiento, locomocion, comida, alojamiento), destacado);
    }

    @AssertTrue(message = "Indica entre 1 y 10 organizadores, uno por línea (máximo 100 caracteres cada uno)")
    public boolean isOrganizadoresValidos() {
        List<String> lista = lineas(organizadores);
        return !lista.isEmpty() && lista.size() <= MAX_ORGANIZADORES && nombresCortos(lista);
    }

    @AssertTrue(message = "Indica hasta 20 expositores, uno por línea (máximo 100 caracteres cada uno)")
    public boolean isExpositoresValidos() {
        List<String> lista = lineas(expositores);
        return lista.size() <= MAX_EXPOSITORES && nombresCortos(lista);
    }

    // Una entrada por línea, sin espacios sobrantes ni líneas vacías
    static List<String> lineas(String texto) {
        if (texto == null) {
            return List.of();
        }
        return Arrays.stream(texto.split("\\R")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private static boolean nombresCortos(List<String> lista) {
        return lista.stream().allMatch(s -> s.length() <= MAX_NOMBRE);
    }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHora() { return hora; }
    public void setHora(LocalTime hora) { this.hora = hora; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getOrganizadores() { return organizadores; }
    public void setOrganizadores(String organizadores) { this.organizadores = organizadores; }
    public String getExpositores() { return expositores; }
    public void setExpositores(String expositores) { this.expositores = expositores; }
    public boolean isEstacionamiento() { return estacionamiento; }
    public void setEstacionamiento(boolean estacionamiento) { this.estacionamiento = estacionamiento; }
    public boolean isLocomocion() { return locomocion; }
    public void setLocomocion(boolean locomocion) { this.locomocion = locomocion; }
    public boolean isComida() { return comida; }
    public void setComida(boolean comida) { this.comida = comida; }
    public boolean isAlojamiento() { return alojamiento; }
    public void setAlojamiento(boolean alojamiento) { this.alojamiento = alojamiento; }
    public boolean isDestacado() { return destacado; }
    public void setDestacado(boolean destacado) { this.destacado = destacado; }
}
