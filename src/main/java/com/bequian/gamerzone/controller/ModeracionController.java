package com.bequian.gamerzone.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bequian.gamerzone.model.MotivoDenuncia;
import com.bequian.gamerzone.service.ModeracionService;
import com.bequian.gamerzone.service.ValidacionException;

// [Privada - ADMIN] Panel de moderación: gestionar la publicación de comentarios
@Controller
@RequestMapping("/admin/comentarios")
@PreAuthorize("hasRole('ADMIN')")
public class ModeracionController {

    private static final String REDIRECT = "redirect:/admin/comentarios?estado=";

    private final ModeracionService moderacionService;

    public ModeracionController(ModeracionService moderacionService) {
        this.moderacionService = moderacionService;
    }

    @GetMapping
    public String listar(@RequestParam(name = "estado", required = false) String estado, Model model) {
        String filtro;
        try {
            filtro = ModeracionService.normalizarFiltro(estado);
        } catch (ValidacionException e) {
            filtro = ModeracionService.FILTRO_PENDIENTES;
        }
        model.addAttribute("filtro", filtro);
        model.addAttribute("comentarios", moderacionService.listar(filtro));
        model.addAttribute("resumen", moderacionService.resumen());
        model.addAttribute("motivos", MotivoDenuncia.values());
        return "admin/comentarios";
    }

    @PostMapping("/{id}/aprobar")
    public String aprobar(@PathVariable("id") Long id,
                          @RequestParam(name = "estado", required = false) String volverA,
                          RedirectAttributes redirect) {
        moderacionService.aprobar(id);
        redirect.addFlashAttribute("mensaje", "Comentario aprobado: ya es visible para todos.");
        return volver(volverA);
    }

    @PostMapping("/{id}/rechazar")
    public String rechazar(@PathVariable("id") Long id,
                           @RequestParam(name = "motivo", required = false) String motivo,
                           @RequestParam(name = "estado", required = false) String volverA,
                           RedirectAttributes redirect) {
        try {
            moderacionService.rechazar(id, motivo);
            redirect.addFlashAttribute("mensaje", "Comentario rechazado: ya no se muestra en el evento.");
        } catch (ValidacionException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return volver(volverA);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable("id") Long id,
                           @RequestParam(name = "estado", required = false) String volverA,
                           RedirectAttributes redirect) {
        moderacionService.eliminar(id);
        redirect.addFlashAttribute("mensaje", "Comentario eliminado.");
        return volver(volverA);
    }

    // Se vuelve a la misma pestaña; el filtro se valida para no reflejar valores arbitrarios en la redirección
    private String volver(String estado) {
        try {
            return REDIRECT + ModeracionService.normalizarFiltro(estado);
        } catch (ValidacionException e) {
            return REDIRECT + ModeracionService.FILTRO_PENDIENTES;
        }
    }
}
