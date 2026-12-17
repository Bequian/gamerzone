package com.bequian.gamerzone.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.bequian.gamerzone.model.Evento;
import com.bequian.gamerzone.service.EventoService;
import com.bequian.gamerzone.service.GestionUsuarioService;
import com.bequian.gamerzone.service.MarcaService;
import com.bequian.gamerzone.service.ModeracionService;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")   // Segunda capa de seguridad
public class AdminController {

    private final EventoService eventoService;
    private final GestionUsuarioService gestionUsuarioService;
    private final ModeracionService moderacionService;
    private final MarcaService marcaService;

    public AdminController(EventoService eventoService, GestionUsuarioService gestionUsuarioService,
                           ModeracionService moderacionService, MarcaService marcaService) {
        this.eventoService = eventoService;
        this.gestionUsuarioService = gestionUsuarioService;
        this.moderacionService = moderacionService;
        this.marcaService = marcaService;
    }

    @GetMapping
    public String panel(Model model) {
        List<Evento> eventos = eventoService.listarTodos();
        model.addAttribute("eventos", eventos);
        model.addAttribute("totalEventos", eventos.size());
        model.addAttribute("totalUsuarios", gestionUsuarioService.listar().size());
        model.addAttribute("comentariosPorRevisar", moderacionService.porRevisar());
        model.addAttribute("marcasPorRevisar", marcaService.porRevisar());
        return "admin/panel";
    }
}