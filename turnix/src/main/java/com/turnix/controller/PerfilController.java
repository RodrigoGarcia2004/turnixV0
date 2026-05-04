package com.turnix.controller;

import com.turnix.dto.ApiDTOs;
import com.turnix.dto.AuthDTOs;
import com.turnix.model.Usuario;
import com.turnix.service.PerfilService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/perfil")
public class PerfilController {

    private final PerfilService perfilService;

    public PerfilController(PerfilService perfilService) {
        this.perfilService = perfilService;
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal Usuario u) {
        if (u == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(ApiDTOs.PerfilDTO.from(u));
    }

    @PutMapping("/me")
    public ResponseEntity<?> actualizar(@AuthenticationPrincipal Usuario u,
                                        @RequestBody AuthDTOs.CambiarPerfilRequest req) {
        if (u == null) return ResponseEntity.status(401).build();
        try {
            Usuario nuevo = perfilService.actualizarPerfil(u, req);
            return ResponseEntity.ok(ApiDTOs.PerfilDTO.from(nuevo));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> subirFoto(@AuthenticationPrincipal Usuario u,
                                       @RequestParam("file") MultipartFile file) {
        if (u == null) return ResponseEntity.status(401).build();
        try {
            Usuario nuevo = perfilService.actualizarFoto(u, file);
            return ResponseEntity.ok(ApiDTOs.PerfilDTO.from(nuevo));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** Acceso público (para mostrar fotos sin token) */
    @GetMapping("/foto/{id}")
    public ResponseEntity<?> verFoto(@PathVariable Long id) {
        Usuario u = perfilService.obtenerPorId(id);
        if (u == null || u.getFotoPerfil() == null || u.getFotoPerfil().length == 0) {
            return ResponseEntity.notFound().build();
        }
        MediaType mt = MediaType.IMAGE_JPEG;
        try { if (u.getFotoMime() != null) mt = MediaType.parseMediaType(u.getFotoMime()); } catch (Exception ignored) {}
        return ResponseEntity.ok().contentType(mt).body(new ByteArrayResource(u.getFotoPerfil()));
    }
}
