package com.turnix.repository;

import com.turnix.model.Turno;
import com.turnix.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface TurnoRepository extends JpaRepository<Turno, Long> {

    @Query("SELECT t FROM Turno t WHERE t.estado = com.turnix.model.Turno$Estado.EN_ESPERA ORDER BY t.id ASC")
    List<Turno> findColaEspera();

    @Query("SELECT t FROM Turno t WHERE t.estado = com.turnix.model.Turno$Estado.EN_ESPERA ORDER BY t.id ASC")
    List<Turno> findFirstEnEsperaOrderByIdAsc(org.springframework.data.domain.Pageable pageable);

    Optional<Turno> findFirstByPacienteAndEstado(Usuario paciente, Turno.Estado estado);

    @Query("SELECT COALESCE(MAX(t.numeroTurno), 0) FROM Turno t")
    Integer maxNumeroTurno();

    /** Historial: turnos COMPLETADO de un paciente, más recientes primero. */
    List<Turno> findByPacienteAndEstadoOrderByFechaDesc(Usuario paciente, Turno.Estado estado);

    /** Historial: turnos COMPLETADO atendidos por un médico, más recientes primero. */
    List<Turno> findByMedicoAndEstadoOrderByFechaDesc(Usuario medico, Turno.Estado estado);

    /** Turno actualmente EN_CONSULTA entre paciente y médico (si existe). */
    @Query("SELECT t FROM Turno t WHERE t.estado = com.turnix.model.Turno$Estado.EN_CONSULTA " +
           "AND ((t.paciente = :u1 AND t.medico = :u2) OR (t.paciente = :u2 AND t.medico = :u1))")
    Optional<Turno> findEnConsultaEntre(Usuario u1, Usuario u2);
}
