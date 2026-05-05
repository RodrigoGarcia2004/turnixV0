package com.turnix.service;

import com.turnix.dto.ApiDTOs;
import com.turnix.model.Mensaje;
import com.turnix.model.Turno;
import com.turnix.model.Usuario;
import com.turnix.model.Valoracion;
import com.turnix.repository.MensajeRepository;
import com.turnix.repository.TurnoRepository;
import com.turnix.repository.UsuarioRepository;
import com.turnix.repository.ValoracionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TurnoService {

    private final TurnoRepository turnoRepo;
    private final UsuarioRepository usuarioRepo;
    private final MensajeRepository mensajeRepo;
    private final ValoracionRepository valoracionRepo;
    private final SimpMessagingTemplate broker;

    public TurnoService(TurnoRepository turnoRepo, UsuarioRepository usuarioRepo,
                        MensajeRepository mensajeRepo, ValoracionRepository valoracionRepo,
                        SimpMessagingTemplate broker) {
        this.turnoRepo = turnoRepo;
        this.usuarioRepo = usuarioRepo;
        this.mensajeRepo = mensajeRepo;
        this.valoracionRepo = valoracionRepo;
        this.broker = broker;
    }

    @Transactional
    public ApiDTOs.TurnoDTO pedirTurno(Usuario paciente) {
        Optional<Turno> existente = turnoRepo.findFirstByPacienteAndEstado(paciente, Turno.Estado.EN_ESPERA);
        if (existente.isPresent())
            throw new IllegalStateException("Ya tienes un turno en espera (#" + existente.get().getNumeroTurno() + ")");

        Turno t = new Turno();
        t.setNumeroTurno(turnoRepo.maxNumeroTurno() + 1);
        t.setCliente(paciente.getNombreCompleto() != null ? paciente.getNombreCompleto() : paciente.getUsuario());
        t.setPaciente(paciente);
        t.setEstado(Turno.Estado.EN_ESPERA);
        t.setFecha(LocalDateTime.now());
        t = turnoRepo.save(t);

        broadcastCola();
        return ApiDTOs.TurnoDTO.from(t);
    }

    @Transactional(readOnly = true)
    public List<ApiDTOs.TurnoDTO> verCola() {
        return turnoRepo.findColaEspera().stream().map(ApiDTOs.TurnoDTO::from).toList();
    }

    @Transactional
    public ApiDTOs.TurnoDTO llamarSiguiente(Usuario medico) {
        List<Turno> primero = turnoRepo.findFirstEnEsperaOrderByIdAsc(PageRequest.of(0, 1));
        if (primero.isEmpty()) throw new IllegalStateException("No hay pacientes en espera");
        Turno t = primero.get(0);
        t.setEstado(Turno.Estado.EN_CONSULTA);
        t.setMedico(medico);
        turnoRepo.save(t);

        // Mensajes SISTEMA al iniciar consulta (persistidos para historial)
        String nombreMedico = medico.getNombreCompleto() != null ? medico.getNombreCompleto() : medico.getUsuario();
        String nombrePac = t.getPaciente() != null
                ? (t.getPaciente().getNombreCompleto() != null ? t.getPaciente().getNombreCompleto() : t.getPaciente().getUsuario())
                : "Paciente";

        Mensaje sis1 = guardarSistema(t, medico,
                "🔒 Consulta iniciada. " + nombreMedico + " atenderá a " + nombrePac + ".");
        Mensaje sis2 = guardarSistema(t, medico,
                "👋 Hola " + nombrePac + ", soy " + nombreMedico + ". Cuéntame qué te ocurre.");

        // Notificar al paciente concreto
        Usuario p = t.getPaciente();
        if (p != null) {
            broker.convertAndSendToUser(p.getUsuario(), "/queue/llamada",
                    java.util.Map.of("turnoId", t.getId(),
                            "medicoId", medico.getId(),
                            "medicoNombre", nombreMedico));
            // Enviar los mensajes SISTEMA por WS para pintar en chat
            broker.convertAndSendToUser(p.getUsuario(), "/queue/chat", ApiDTOs.MensajeDTO.from(sis1));
            broker.convertAndSendToUser(p.getUsuario(), "/queue/chat", ApiDTOs.MensajeDTO.from(sis2));
        }
        broker.convertAndSendToUser(medico.getUsuario(), "/queue/chat", ApiDTOs.MensajeDTO.from(sis1));
        broker.convertAndSendToUser(medico.getUsuario(), "/queue/chat", ApiDTOs.MensajeDTO.from(sis2));

        broadcastCola();
        return ApiDTOs.TurnoDTO.from(t);
    }

    @Transactional
    public ApiDTOs.TurnoDTO finalizar(Long turnoId, Usuario medico) {
        Turno t = turnoRepo.findById(turnoId)
                .orElseThrow(() -> new IllegalArgumentException("Turno no encontrado"));
        if (t.getMedico() == null || !t.getMedico().getId().equals(medico.getId()))
            throw new IllegalStateException("Este turno no te pertenece");

        Mensaje sis = guardarSistema(t, medico, "🛑 Consulta finalizada por el médico.");
        t.setEstado(Turno.Estado.COMPLETADO);
        t.setFechaFinalizado(LocalDateTime.now());
        turnoRepo.save(t);

        Usuario p = t.getPaciente();
        if (p != null) {
            broker.convertAndSendToUser(p.getUsuario(), "/queue/chat", ApiDTOs.MensajeDTO.from(sis));
            broker.convertAndSendToUser(p.getUsuario(), "/queue/sistema",
                    java.util.Map.of("evento", "CONSULTA_FINALIZADA",
                            "medicoId", medico.getId(),
                            "medicoNombre", medico.getNombreCompleto() != null ? medico.getNombreCompleto() : medico.getUsuario(),
                            "turnoId", t.getId()));
        }
        broker.convertAndSendToUser(medico.getUsuario(), "/queue/chat", ApiDTOs.MensajeDTO.from(sis));
        broadcastCola();
        return ApiDTOs.TurnoDTO.from(t);
    }

    public void broadcastCola() {
        List<ApiDTOs.TurnoDTO> turnos = verCola();
        broker.convertAndSend("/topic/cola", new ApiDTOs.ColaUpdateDTO(turnos.size(), turnos));
    }

    @Transactional
    public ApiDTOs.ValoracionResponse valorarMedico(Usuario paciente, ApiDTOs.ValoracionRequest req) {
        if (req.estrellas() < 1 || req.estrellas() > 5) throw new IllegalArgumentException("Las estrellas deben estar entre 1 y 5");
        Usuario m = usuarioRepo.findById(req.medicoId())
                .orElseThrow(() -> new IllegalArgumentException("Médico no encontrado"));

        Valoracion v = new Valoracion();
        v.setMedico(m);
        v.setPaciente(paciente);
        if (req.turnoId() != null) v.setTurno(turnoRepo.findById(req.turnoId()).orElse(null));
        v.setEstrellas(req.estrellas());
        v.setComentario(req.comentario());
        v.setFecha(LocalDateTime.now());
        valoracionRepo.save(v);

        m.setSumaValoraciones(m.getSumaValoraciones() + req.estrellas());
        m.setTotalVotos(m.getTotalVotos() + 1);
        usuarioRepo.save(m);

        ApiDTOs.ValoracionResponse resp = new ApiDTOs.ValoracionResponse(m.getMedia(), m.getTotalVotos());
        broker.convertAndSendToUser(m.getUsuario(), "/queue/valoracion", resp);
        return resp;
    }

    @Transactional(readOnly = true)
    public List<ApiDTOs.TurnoDTO> historial(Usuario u) {
        List<Turno> turnos = (u.getRol() == Usuario.Rol.PACIENTE)
                ? turnoRepo.findByPacienteAndEstadoOrderByFechaDesc(u, Turno.Estado.COMPLETADO)
                : turnoRepo.findByMedicoAndEstadoOrderByFechaDesc(u, Turno.Estado.COMPLETADO);
        return turnos.stream().map(ApiDTOs.TurnoDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDTOs.MensajeDTO> mensajesDeTurno(Long turnoId, Usuario u) {
        Turno t = turnoRepo.findById(turnoId)
                .orElseThrow(() -> new IllegalArgumentException("Turno no encontrado"));
        boolean autorizado = (t.getPaciente() != null && t.getPaciente().getId().equals(u.getId()))
                || (t.getMedico() != null && t.getMedico().getId().equals(u.getId()))
                || u.getRol() == Usuario.Rol.ADMIN;
        if (!autorizado) throw new IllegalStateException("No tienes acceso a esta consulta");
        return mensajeRepo.findByTurnoOrderByFechaEnvioAsc(t).stream().map(ApiDTOs.MensajeDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ApiDTOs.ValoracionDTO> valoracionesRecibidas(Usuario medico) {
        return valoracionRepo.findByMedicoOrderByFechaDesc(medico)
                .stream().map(ApiDTOs.ValoracionDTO::from).toList();
    }

    /** Guarda un mensaje tipo SISTEMA y lo asocia al turno. */
    private Mensaje guardarSistema(Turno t, Usuario emisor, String texto) {
        Mensaje m = new Mensaje();
        m.setTurno(t);
        m.setEmisor(emisor);
        m.setTipo(Mensaje.Tipo.SISTEMA);
        m.setContenido(texto);
        m.setFechaEnvio(LocalDateTime.now());
        return mensajeRepo.save(m);
    }
}
