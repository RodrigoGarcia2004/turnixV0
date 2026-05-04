package com.turnix.service;

import com.turnix.dto.ApiDTOs;
import com.turnix.model.Turno;
import com.turnix.model.Usuario;
import com.turnix.repository.TurnoRepository;
import com.turnix.repository.UsuarioRepository;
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
    private final SimpMessagingTemplate broker;

    public TurnoService(TurnoRepository turnoRepo, UsuarioRepository usuarioRepo, SimpMessagingTemplate broker) {
        this.turnoRepo = turnoRepo;
        this.usuarioRepo = usuarioRepo;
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

        // Notificar al paciente concreto
        Usuario p = t.getPaciente();
        if (p != null) {
            broker.convertAndSendToUser(p.getUsuario(), "/queue/llamada",
                    java.util.Map.of("turnoId", t.getId(),
                            "medicoId", medico.getId(),
                            "medicoNombre", medico.getNombreCompleto() != null ? medico.getNombreCompleto() : medico.getUsuario()));
        }
        broadcastCola();
        return ApiDTOs.TurnoDTO.from(t);
    }

    @Transactional
    public ApiDTOs.TurnoDTO finalizar(Long turnoId, Usuario medico) {
        Turno t = turnoRepo.findById(turnoId)
                .orElseThrow(() -> new IllegalArgumentException("Turno no encontrado"));
        if (t.getMedico() == null || !t.getMedico().getId().equals(medico.getId()))
            throw new IllegalStateException("Este turno no te pertenece");
        t.setEstado(Turno.Estado.COMPLETADO);
        t.setFechaFinalizado(LocalDateTime.now());
        turnoRepo.save(t);

        Usuario p = t.getPaciente();
        if (p != null) {
            broker.convertAndSendToUser(p.getUsuario(), "/queue/sistema",
                    java.util.Map.of("evento", "CONSULTA_FINALIZADA",
                            "medicoId", medico.getId(),
                            "medicoNombre", medico.getNombreCompleto() != null ? medico.getNombreCompleto() : medico.getUsuario(),
                            "turnoId", t.getId()));
        }
        broadcastCola();
        return ApiDTOs.TurnoDTO.from(t);
    }

    public void broadcastCola() {
        List<ApiDTOs.TurnoDTO> turnos = verCola();
        broker.convertAndSend("/topic/cola", new ApiDTOs.ColaUpdateDTO(turnos.size(), turnos));
    }

    @Transactional
    public ApiDTOs.ValoracionResponse valorarMedico(Long medicoId, int estrellas) {
        if (estrellas < 1 || estrellas > 5) throw new IllegalArgumentException("Las estrellas deben estar entre 1 y 5");
        Usuario m = usuarioRepo.findById(medicoId)
                .orElseThrow(() -> new IllegalArgumentException("Médico no encontrado"));
        m.setSumaValoraciones(m.getSumaValoraciones() + estrellas);
        m.setTotalVotos(m.getTotalVotos() + 1);
        usuarioRepo.save(m);

        ApiDTOs.ValoracionResponse resp = new ApiDTOs.ValoracionResponse(m.getMedia(), m.getTotalVotos());
        broker.convertAndSendToUser(m.getUsuario(), "/queue/valoracion", resp);
        return resp;
    }
}
