package com.turnix.repository;

import com.turnix.model.Mensaje;
import com.turnix.model.Turno;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {
    List<Mensaje> findByTurnoOrderByFechaEnvioAsc(Turno turno);
}
