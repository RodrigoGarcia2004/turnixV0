package com.turnix.controller;

import com.turnix.dto.ApiDTOs;
import com.turnix.model.Usuario;
import com.turnix.repository.UsuarioRepository;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Optional;

/**
 * Señalización WebRTC sobre STOMP para videollamada 1‑a‑1 médico/paciente.
 *
 * Frontend hace:
 *   stomp.subscribe('/user/queue/webrtc', cb)
 *   stomp.send('/app/webrtc', {tipo, para, payload})
 */
@Controller
public class WebRTCController {

    private final SimpMessagingTemplate broker;
    private final UsuarioRepository usuarioRepo;

    public WebRTCController(SimpMessagingTemplate broker, UsuarioRepository usuarioRepo) {
        this.broker = broker;
        this.usuarioRepo = usuarioRepo;
    }

    @MessageMapping("/webrtc")
    public void signal(@Payload ApiDTOs.SignalingMessage msg, Principal principal) {
        if (principal == null || msg.para() == null) return;
        Optional<Usuario> emisorOpt = usuarioRepo.findByUsuario(principal.getName());
        Optional<Usuario> destOpt = usuarioRepo.findById(msg.para());
        if (emisorOpt.isEmpty() || destOpt.isEmpty()) return;

        ApiDTOs.SignalingMessage out = new ApiDTOs.SignalingMessage(
                msg.tipo(),
                emisorOpt.get().getId(),
                msg.para(),
                msg.payload());
        broker.convertAndSendToUser(destOpt.get().getUsuario(), "/queue/webrtc", out);
    }
}
