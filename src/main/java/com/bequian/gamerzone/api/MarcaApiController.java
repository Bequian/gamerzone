package com.bequian.gamerzone.api;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bequian.gamerzone.api.dto.MarcaRequest;
import com.bequian.gamerzone.api.dto.MarcaResponse;
import com.bequian.gamerzone.api.dto.RechazoRequest;
import com.bequian.gamerzone.model.SeccionPublicidad;
import com.bequian.gamerzone.service.MarcaService;
import com.bequian.gamerzone.service.ValidacionException;

import jakarta.validation.Valid;

/**
 * API de marcas y publicidad:
 * - [PÚBLICA] GET /api/marcas?seccion=INICIO: publicidad aprobada de una sección.
 * - [EMPRESA] /api/empresa/marcas: CRUD de las marcas propias (con token JWT de una empresa).
 * - [ADMIN] /api/admin/marcas: revisión (aprobar, rechazar, eliminar).
 */
@RestController
@RequestMapping("/api")
public class MarcaApiController {

    private final MarcaService marcaService;

    public MarcaApiController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping("/marcas")
    public List<MarcaResponse> publicadas(@RequestParam(name = "seccion", defaultValue = "INICIO") String seccion) {
        SeccionPublicidad valida;
        try {
            valida = SeccionPublicidad.valueOf(seccion.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidacionException("Sección no válida");
        }
        return marcaService.publicadasEn(valida).stream().map(MarcaResponse::desde).toList();
    }

    // ===== EMPRESA =====

    @GetMapping("/empresa/marcas")
    @PreAuthorize("hasRole('EMPRESA')")
    public List<MarcaResponse> propias(Authentication auth) {
        return marcaService.deEmpresa(auth.getName()).stream().map(MarcaResponse::desde).toList();
    }

    @PostMapping("/empresa/marcas")
    @PreAuthorize("hasRole('EMPRESA')")
    public ResponseEntity<MarcaResponse> crear(@RequestBody MarcaRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(MarcaResponse.desde(marcaService.crear(auth.getName(), request)));
    }

    @PutMapping("/empresa/marcas/{id}")
    @PreAuthorize("hasRole('EMPRESA')")
    public MarcaResponse actualizar(@PathVariable("id") Long id, @RequestBody MarcaRequest request,
                                    Authentication auth) {
        return MarcaResponse.desde(marcaService.actualizar(id, auth.getName(), request));
    }

    @DeleteMapping("/empresa/marcas/{id}")
    @PreAuthorize("hasRole('EMPRESA')")
    public ResponseEntity<Void> eliminarPropia(@PathVariable("id") Long id, Authentication auth) {
        marcaService.eliminarPropia(id, auth.getName());
        return ResponseEntity.noContent().build();
    }

    // ===== ADMIN =====

    // ?estado=PENDIENTE (por defecto) | APROBADA | RECHAZADA | TODAS
    @GetMapping("/admin/marcas")
    @PreAuthorize("hasRole('ADMIN')")
    public List<MarcaResponse> listar(@RequestParam(name = "estado", required = false) String estado) {
        return marcaService.listar(estado).stream().map(MarcaResponse::desde).toList();
    }

    @GetMapping("/admin/marcas/resumen")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Long> resumen() {
        return marcaService.resumen();
    }

    @PutMapping("/admin/marcas/{id}/aprobar")
    @PreAuthorize("hasRole('ADMIN')")
    public MarcaResponse aprobar(@PathVariable("id") Long id) {
        return MarcaResponse.desde(marcaService.aprobar(id));
    }

    @PutMapping("/admin/marcas/{id}/rechazar")
    @PreAuthorize("hasRole('ADMIN')")
    public MarcaResponse rechazar(@PathVariable("id") Long id,
                                  @Valid @RequestBody(required = false) RechazoRequest request) {
        return MarcaResponse.desde(marcaService.rechazar(id, request == null ? null : request.motivo()));
    }

    @DeleteMapping("/admin/marcas/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        marcaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
