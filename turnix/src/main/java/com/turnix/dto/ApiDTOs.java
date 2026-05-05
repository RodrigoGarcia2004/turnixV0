package com.turnix.dto;

import com.turnix.model.Mensaje;
import com.turnix.model.Turno;
import com.turnix.model.Usuario;
import com.turnix.model.Valoracion;
import java.time.LocalDateTime;

public class ApiDTOs {

    public record TurnoDTO(Long id, Integer numero, String cliente, Long pacienteId,
                           Long medicoId, String medicoNombre,
                           String estado, LocalDateTime fecha, LocalDateTime fechaFinalizado) {
        public static TurnoDTO from(Turno t) {
            return new TurnoDTO(t.getId(), t.getNumeroTurno(), t.getCliente(),
                    t.getPaciente() != null ? t.getPaciente().getId() : null,
                    t.getMedico() != null ? t.getMedico().getId() : null,
                    t.getMedico() != null ? (t.getMedico().getNombreCompleto() != null ? t.getMedico().getNombreCompleto() : t.getMedico().getUsuario()) : null,
                    t.getEstado().name(), t.getFecha(), t.getFechaFinalizado());
        }
    }

    public record MensajeDTO(Long id, Long turnoId, Long emisorId, String emisorNombre,
                             String tipo, String contenido, Long imagenId,
                             LocalDateTime fechaEnvio) {
        public static MensajeDTO from(Mensaje m) {
            return new MensajeDTO(
                    m.getId(),
                    m.getTurno() != null ? m.getTurno().getId() : null,
                    m.getEmisor() != null ? m.getEmisor().getId() : null,
                    m.getEmisor() != null
                            ? (m.getEmisor().getNombreCompleto() != null ? m.getEmisor().getNombreCompleto() : m.getEmisor().getUsuario())
                            : "Sistema",
                    m.getTipo().name(),
                    m.getContenido(),
                    m.getTipo() == Mensaje.Tipo.IMAGEN ? m.getId() : null,
                    m.getFechaEnvio());
        }
    }

    public record PerfilDTO(Long id, String usuario, String nombreCompleto, String email, String rol,
                            boolean tieneFoto, double mediaValoraciones, int totalVotos) {
        public static PerfilDTO from(Usuario u) {
            return new PerfilDTO(u.getId(), u.getUsuario(), u.getNombreCompleto(), u.getEmail(),
                    u.getRol().name(), u.getFotoPerfil() != null && u.getFotoPerfil().length > 0,
                    u.getMedia(), u.getTotalVotos());
        }
    }

    public record ColaUpdateDTO(int total, java.util.List<TurnoDTO> turnos) {}

    public record ChatMessageRequest(Long destinatarioId, String contenido) {}

    public record SignalingMessage(String tipo, Long de, Long para, Object payload) {}

    public record ValoracionRequest(Long medicoId, Long turnoId, int estrellas, String comentario) {}

    public record ValoracionResponse(double media, int totalVotos) {}

    public record ValoracionDTO(Long id, int estrellas, String comentario, String pacienteNombre,
                                Long turnoId, LocalDateTime fecha) {
        public static ValoracionDTO from(Valoracion v) {
            String nom = v.getPaciente() != null
                    ? (v.getPaciente().getNombreCompleto() != null ? v.getPaciente().getNombreCompleto() : v.getPaciente().getUsuario())
                    : "Anónimo";
            return new ValoracionDTO(v.getId(), v.getEstrellas(), v.getComentario(), nom,
                    v.getTurno() != null ? v.getTurno().getId() : null, v.getFecha());
        }
    }
}
