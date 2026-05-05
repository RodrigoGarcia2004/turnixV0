package com.turnix.repository;

import com.turnix.model.Usuario;
import com.turnix.model.Valoracion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ValoracionRepository extends JpaRepository<Valoracion, Long> {
    List<Valoracion> findByMedicoOrderByFechaDesc(Usuario medico);
}
