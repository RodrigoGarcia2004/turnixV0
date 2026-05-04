package com.turnix.controller;

import com.turnix.dto.ApiDTOs;
import com.turnix.model.Mensaje;
import com.turnix.model.Usuario;
import com.turnix.service.ChatService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/enviar")
    public ResponseEntity<?> enviar(@AuthenticationPrincipal Usuario u,
                                    @RequestBody ApiDTOs.ChatMessageRequest req) {
        if (u == null) return ResponseEntity.status(401).build();
        try {
            return ResponseEntity.ok(chatService.enviarTexto(u, req.destinatarioId(), req.contenido()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> imagen(@AuthenticationPrincipal Usuario u,
                                    @RequestParam("destinatarioId") Long destinatarioId,
                                    @RequestParam("file") MultipartFile file) {
        if (u == null) return ResponseEntity.status(401).build();
        try {
            return ResponseEntity.ok(chatService.enviarImagen(u, destinatarioId, file));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/imagen/{id}")
    public ResponseEntity<?> verImagen(@PathVariable Long id) {
        Mensaje m = chatService.obtenerMensaje(id);
        if (m == null || m.getImagen() == null) return ResponseEntity.notFound().build();
        MediaType mt = MediaType.IMAGE_JPEG;
        try { if (m.getImagenMime() != null) mt = MediaType.parseMediaType(m.getImagenMime()); } catch (Exception ignored) {}
        return ResponseEntity.ok().contentType(mt).body(new ByteArrayResource(m.getImagen()));
    }
}
