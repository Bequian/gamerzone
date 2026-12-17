package com.bequian.gamerzone.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.bequian.gamerzone.model.Marca;
import com.bequian.gamerzone.service.MarcaService;
import com.bequian.gamerzone.service.ValidacionException;

// [Privada - ADMIN] Revisión de la publicidad de las empresas antes de publicarla
@Controller
@RequestMapping("/admin/marcas")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMarcaController {

    private static final String REDIRECT = "redirect:/admin/marcas?estado=";

    private final MarcaService marcaService;

    public AdminMarcaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    public String listar(@RequestParam(name = "estado", required = false) String estado, Model model) {
        String filtro = filtroSeguro(estado);
        List<Marca> marcas = marcaService.listar(filtro);
        model.addAttribute("filtro", filtro);
        model.addAttribute("marcas", marcas);
        model.addAttribute("alertas", marcaService.alertas(marcas));
        model.addAttribute("resumen", marcaService.resumen());
        return "admin/marcas";
    }

    @PostMapping("/{id}/aprobar")
    public String aprobar(@PathVariable("id") Long id,
                          @RequestParam(name = "estado", required = false) String volverA,
                          RedirectAttributes redirect) {
        marcaService.aprobar(id);
        redirect.addFlashAttribute("mensaje", "Marca aprobada: su publicidad ya se muestra en el sitio.");
        return REDIRECT + filtroSeguro(volverA);
    }

    @PostMapping("/{id}/rechazar")
    public String rechazar(@PathVariable("id") Long id,
                           @RequestParam(name = "motivo", required = false) String motivo,
                           @RequestParam(name = "estado", required = false) String volverA,
                           RedirectAttributes redirect) {
        try {
            marcaService.rechazar(id, motivo);
            redirect.addFlashAttribute("mensaje", "Marca rechazada: la empresa verá el motivo.");
        } catch (ValidacionException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT + filtroSeguro(volverA);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable("id") Long id,
                           @RequestParam(name = "estado", required = false) String volverA,
                           RedirectAttributes redirect) {
        marcaService.eliminar(id);
        redirect.addFlashAttribute("mensaje", "Marca eliminada.");
        return REDIRECT + filtroSeguro(volverA);
    }

    // El filtro se valida para no reflejar valores arbitrarios en la vista ni en la redirección
    private static String filtroSeguro(String estado) {
        try {
            return MarcaService.normalizarFiltro(estado);
        } catch (ValidacionException e) {
            return MarcaService.normalizarFiltro(null);
        }
    }
}
