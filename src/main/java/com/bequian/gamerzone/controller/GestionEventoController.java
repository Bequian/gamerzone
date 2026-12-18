package com.bequian.gamerzone.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bequian.gamerzone.model.Evento;
import com.bequian.gamerzone.model.EventoForm;
import com.bequian.gamerzone.service.EventoService;

import jakarta.validation.Valid;

/**
 * [Privada - ORGANIZADOR o ADMIN] Crear, editar y eliminar eventos desde el sitio web.
 * Usa el mismo EventoService que la API, por lo que las reglas son iguales en ambos canales.
 */
@Controller
@RequestMapping("/eventos")
@PreAuthorize("hasAnyRole('ORGANIZADOR', 'ADMIN')")
public class GestionEventoController {

    private static final String VISTA_FORM = "eventos/form";
    private static final String FORM = "evento";

    private final EventoService eventoService;

    public GestionEventoController(EventoService eventoService) {
        this.eventoService = eventoService;
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute(FORM, new EventoForm());
        return formulario(model, null);
    }

    @PostMapping("/nuevo")
    public String crear(@Valid @ModelAttribute(FORM) EventoForm form, BindingResult resultado,
                        Model model, RedirectAttributes redirect) {
        if (resultado.hasErrors()) {
            return formulario(model, null);
        }
        Evento creado = eventoService.crear(form.aRequest());
        redirect.addFlashAttribute("mensajeEvento", "Evento publicado.");
        return "redirect:/eventos/" + creado.getId();
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable("id") Long id, Model model) {
        model.addAttribute(FORM, EventoForm.desde(obtener(id)));
        return formulario(model, id);
    }

    @PostMapping("/{id}/editar")
    public String actualizar(@PathVariable("id") Long id, @Valid @ModelAttribute(FORM) EventoForm form,
                             BindingResult resultado, Model model, RedirectAttributes redirect) {
        obtener(id);
        if (resultado.hasErrors()) {
            return formulario(model, id);
        }
        eventoService.actualizar(id, form.aRequest());
        redirect.addFlashAttribute("mensajeEvento", "Cambios guardados.");
        return "redirect:/eventos/" + id;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable("id") Long id, RedirectAttributes redirect) {
        if (!eventoService.eliminar(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado");
        }
        redirect.addFlashAttribute("mensajeEvento", "Evento eliminado.");
        return "redirect:/eventos";
    }

    private Evento obtener(Long id) {
        return eventoService.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
    }

    private String formulario(Model model, Long id) {
        model.addAttribute("eventoId", id);
        model.addAttribute("categorias", eventoService.categorias());
        model.addAttribute("ubicaciones", eventoService.ubicaciones());
        return VISTA_FORM;
    }
}
