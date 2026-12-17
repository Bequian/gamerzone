package com.bequian.gamerzone.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bequian.gamerzone.model.MarcaForm;
import com.bequian.gamerzone.model.SeccionPublicidad;
import com.bequian.gamerzone.service.EventoService;
import com.bequian.gamerzone.service.MarcaService;
import com.bequian.gamerzone.service.ValidacionException;

// [Privada - EMPRESA] La empresa gestiona sus marcas: datos, secciones donde se publicita y eventos donde estará
@Controller
@RequestMapping("/empresa/marcas")
@PreAuthorize("hasRole('EMPRESA')")
public class EmpresaMarcaController {

    private static final String VISTA_FORM = "empresa/marca-form";
    private static final String REDIRECT_LISTA = "redirect:/empresa/marcas";

    private final MarcaService marcaService;
    private final EventoService eventoService;

    public EmpresaMarcaController(MarcaService marcaService, EventoService eventoService) {
        this.marcaService = marcaService;
        this.eventoService = eventoService;
    }

    @GetMapping
    public String listar(Authentication auth, Model model) {
        model.addAttribute("marcas", marcaService.deEmpresa(auth.getName()));
        model.addAttribute("maximo", MarcaService.MAX_MARCAS_POR_EMPRESA);
        return "empresa/marcas";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        return formulario(model, new MarcaForm(), null);
    }

    @PostMapping("/nueva")
    public String crear(@ModelAttribute("marca") MarcaForm form, Authentication auth,
                        Model model, RedirectAttributes redirect) {
        try {
            marcaService.crear(auth.getName(), form.aRequest());
        } catch (ValidacionException e) {
            model.addAttribute("error", e.getMessage());
            return formulario(model, form, null);
        }
        redirect.addFlashAttribute("mensaje", "Marca enviada a revisión: se publicará cuando un administrador la apruebe.");
        return REDIRECT_LISTA;
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable("id") Long id, Authentication auth, Model model) {
        return formulario(model, MarcaForm.desde(marcaService.obtenerPropia(id, auth.getName())), id);
    }

    @PostMapping("/{id}/editar")
    public String actualizar(@PathVariable("id") Long id, @ModelAttribute("marca") MarcaForm form,
                             Authentication auth, Model model, RedirectAttributes redirect) {
        try {
            marcaService.actualizar(id, auth.getName(), form.aRequest());
        } catch (ValidacionException e) {
            model.addAttribute("error", e.getMessage());
            return formulario(model, form, id);
        }
        redirect.addFlashAttribute("mensaje", "Cambios guardados: la marca volvió a revisión.");
        return REDIRECT_LISTA;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable("id") Long id, Authentication auth, RedirectAttributes redirect) {
        marcaService.eliminarPropia(id, auth.getName());
        redirect.addFlashAttribute("mensaje", "Marca eliminada.");
        return REDIRECT_LISTA;
    }

    private String formulario(Model model, MarcaForm form, Long id) {
        model.addAttribute("marca", form);
        model.addAttribute("marcaId", id);
        model.addAttribute("secciones", SeccionPublicidad.values());
        model.addAttribute("eventos", eventoService.listarTodos());
        return VISTA_FORM;
    }
}
