package com.bequian.gamerzone.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bequian.gamerzone.api.dto.ComentarioModeracionResponse;
import com.bequian.gamerzone.api.dto.RechazoRequest;
import com.bequian.gamerzone.service.ModeracionService;

import jakarta.validation.Valid;

// [Privada - ADMIN] API para gestionar la publicación de comentarios (requiere token JWT de un administrador)
@RestController
@RequestMapping("/api/admin/comentarios")
@PreAuthorize("hasRole('ADMIN')")
public class ModeracionApiController {

    private final ModeracionService moderacionService;

    public ModeracionApiController(ModeracionService moderacionService) {
        this.moderacionService = moderacionService;
    }

    // ?estado=PENDIENTE (por defecto) | DENUNCIADOS | PUBLICADO | RECHAZADO | TODOS
    @GetMapping
    public List<ComentarioModeracionResponse> listar(@RequestParam(name = "estado", required = false) String estado) {
        return moderacionService.listar(estado);
    }

    @GetMapping("/resumen")
    public Map<String, Long> resumen() {
        return moderacionService.resumen();
    }

    @PutMapping("/{id}/aprobar")
    public ComentarioModeracionResponse aprobar(@PathVariable("id") Long id) {
        return moderacionService.aprobar(id);
    }

    @PutMapping("/{id}/rechazar")
    public ComentarioModeracionResponse rechazar(@PathVariable("id") Long id,
                                                 @Valid @RequestBody(required = false) RechazoRequest request) {
        return moderacionService.rechazar(id, request == null ? null : request.motivo());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        moderacionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
