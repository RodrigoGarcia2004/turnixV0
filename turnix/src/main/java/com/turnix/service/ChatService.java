package com.turnix.service;

import com.turnix.dto.ApiDTOs;
import com.turnix.model.Mensaje;
import com.turnix.model.Turno;
import com.turnix.model.Usuario;
import com.turnix.repository.MensajeRepository;
import com.turnix.repository.TurnoRepository;
import com.turnix.repository.UsuarioRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class ChatService {

    private final MensajeRepository mensajeRepo;
    private final UsuarioRepository usuarioRepo;
    private final TurnoRepository turnoRepo;
    private final SimpMessagingTemplate broker;

    public ChatService(MensajeRepository mensajeRepo, UsuarioRepository usuarioRepo,
                       TurnoRepository turnoRepo, SimpMessagingTemplate broker) {
        this.mensajeRepo = mensajeRepo;
        this.usuarioRepo = usuarioRepo;
        this.turnoRepo = turnoRepo;
        this.broker = broker;
    }

    @Transactional
    public ApiDTOs.MensajeDTO enviarTexto(Usuario emisor, Long destinatarioId, String texto) {
        Usuario destino = usuarioRepo.findById(destinatarioId)
                .orElseThrow(() -> new IllegalArgumentException("Destinatario no encontrado"));
        Mensaje m = new Mensaje();
        m.setEmisor(emisor);
        m.setTipo(Mensaje.Tipo.TEXTO);
        m.setContenido(texto);
        m.setFechaEnvio(LocalDateTime.now());
        // Vincular al turno EN_CONSULTA entre emisor y destino (si existe)
        Optional<Turno> activo = turnoRepo.findEnConsultaEntre(emisor, destino);
        activo.ifPresent(m::setTurno);
        m = mensajeRepo.save(m);

        ApiDTOs.MensajeDTO dto = ApiDTOs.MensajeDTO.from(m);
        broker.convertAndSendToUser(destino.getUsuario(), "/queue/chat", dto);
        broker.convertAndSendToUser(emisor.getUsuario(), "/queue/chat-self", dto);
        return dto;
    }

    @Transactional
    public ApiDTOs.MensajeDTO enviarImagen(Usuario emisor, Long destinatarioId, MultipartFile file) throws IOException {
        Usuario destino = usuarioRepo.findById(destinatarioId)
                .orElseThrow(() -> new IllegalArgumentException("Destinatario no encontrado"));
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Archivo vacío");
        if (file.getSize() > 8L * 1024 * 1024)
            throw new IllegalArgumentException("La imagen no puede superar 8 MB");

        Mensaje m = new Mensaje();
        m.setEmisor(emisor);
        m.setTipo(Mensaje.Tipo.IMAGEN);
        m.setContenido(file.getOriginalFilename());
        m.setImagen(file.getBytes());
        m.setImagenMime(file.getContentType() != null ? file.getContentType() : "image/jpeg");
        m.setFechaEnvio(LocalDateTime.now());
        Optional<Turno> activo = turnoRepo.findEnConsultaEntre(emisor, destino);
        activo.ifPresent(m::setTurno);
        m = mensajeRepo.save(m);

        ApiDTOs.MensajeDTO dto = ApiDTOs.MensajeDTO.from(m);
        broker.convertAndSendToUser(destino.getUsuario(), "/queue/chat", dto);
        broker.convertAndSendToUser(emisor.getUsuario(), "/queue/chat-self", dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public Mensaje obtenerMensaje(Long id) {
        return mensajeRepo.findById(id).orElse(null);
    }
}
