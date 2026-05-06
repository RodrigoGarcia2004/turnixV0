package com.turnix.config;

import com.turnix.model.Usuario;
import com.turnix.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    public CommandLineRunner seed(UsuarioRepository repo, PasswordEncoder encoder) {
        return args -> {
            if (!repo.existsByUsuario("medico1")) {
                Usuario m = new Usuario();
                m.setUsuario("medico1");
                m.setPassword(encoder.encode("1234"));
                m.setRol(Usuario.Rol.MEDICO);
                m.setNombreCompleto("Dr. García");
                m.setEmail("dr.garcia@turnix.local");
                m.setEmailVerificado(true);
                repo.save(m);
            }
            if (!repo.existsByUsuario("admin")) {
                Usuario a = new Usuario();
                a.setUsuario("admin");
                a.setPassword(encoder.encode("admin123"));
                a.setRol(Usuario.Rol.ADMIN);
                a.setNombreCompleto("Administrador");
                a.setEmail("admin@turnix.local");
                a.setEmailVerificado(true);
                repo.save(a);
            }
            if (!repo.existsByUsuario("user1")) {
                Usuario p = new Usuario();
                p.setUsuario("user1");
                p.setPassword(encoder.encode("1234"));
                p.setRol(Usuario.Rol.PACIENTE);
                p.setNombreCompleto("Juan Pérez");
                p.setEmail("juan@example.com");
                p.setEmailVerificado(true); // Usuario demo ya verificado
                repo.save(p);
            }
        };
    }
}
