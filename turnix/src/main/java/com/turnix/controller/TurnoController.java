package com.turnix.controller;

import com.turnix.dto.ApiDTOs;
import com.turnix.model.Usuario;
import com.turnix.service.TurnoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/turnos")
public class TurnoController {

    private final TurnoService turnoService;

    public TurnoController(TurnoService turnoService) {
        this.turnoService = turnoService;
    }

    @GetMapping
    public ResponseEntity<?> verCola() {
        return ResponseEntity.ok(turnoService.verCola());
    }

    @PostMapping("/pedir")
    public ResponseEntity<?> pedir(@AuthenticationPrincipal Usuario u) {
        if (u == null) return ResponseEntity.status(401).build();
        if (u.getRol() != Usuario.Rol.PACIENTE)
            return ResponseEntity.status(403).body(Map.of("error", "Solo pacientes"));
        try {
            return ResponseEntity.ok(turnoService.pedirTurno(u));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/llamar-siguiente")
    public ResponseEntity<?> llamarSiguiente(@AuthenticationPrincipal Usuario u) {
        if (u == null) return ResponseEntity.status(401).build();
        if (u.getRol() != Usuario.Rol.MEDICO && u.getRol() != Usuario.Rol.ADMIN)
            return ResponseEntity.status(403).body(Map.of("error", "Solo médicos"));
        try {
            return ResponseEntity.ok(turnoService.llamarSiguiente(u));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/finalizar")
    public ResponseEntity<?> finalizar(@AuthenticationPrincipal Usuario u, @PathVariable Long id) {
        if (u == null) return ResponseEntity.status(401).build();
        if (u.getRol() != Usuario.Rol.MEDICO && u.getRol() != Usuario.Rol.ADMIN)
            return ResponseEntity.status(403).body(Map.of("error", "Solo médicos"));
        try {
            return ResponseEntity.ok(turnoService.finalizar(id, u));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/valorar")
    public ResponseEntity<?> valorar(@AuthenticationPrincipal Usuario u,
                                     @RequestBody ApiDTOs.ValoracionRequest req) {
        if (u == null) return ResponseEntity.status(401).build();
        try {
            return ResponseEntity.ok(turnoService.valorarMedico(u, req));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** Historial de consultas COMPLETADO del usuario actual. */
    @GetMapping("/historial")
    public ResponseEntity<?> historial(@AuthenticationPrincipal Usuario u) {
        if (u == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(turnoService.historial(u));
    }

    /** Mensajes de un turno (solo paciente, médico que lo atendió o admin). */
    @GetMapping("/{id}/mensajes")
    public ResponseEntity<?> mensajes(@AuthenticationPrincipal Usuario u, @PathVariable Long id) {
        if (u == null) return ResponseEntity.status(401).build();
        try {
            return ResponseEntity.ok(turnoService.mensajesDeTurno(id, u));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** Valoraciones con comentarios recibidas por el médico actual. */
    @GetMapping("/valoraciones")
    public ResponseEntity<?> valoracionesRecibidas(@AuthenticationPrincipal Usuario u) {
        if (u == null) return ResponseEntity.status(401).build();
        if (u.getRol() != Usuario.Rol.MEDICO && u.getRol() != Usuario.Rol.ADMIN)
            return ResponseEntity.status(403).body(Map.of("error", "Solo médicos"));
        return ResponseEntity.ok(turnoService.valoracionesRecibidas(u));
    }
}
