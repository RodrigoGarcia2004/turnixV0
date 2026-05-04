package com.turnix.service;

import com.turnix.dto.AuthDTOs;
import com.turnix.model.Usuario;
import com.turnix.repository.UsuarioRepository;
import com.turnix.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;

    public AuthService(UsuarioRepository repo, PasswordEncoder encoder, JwtUtil jwtUtil) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public AuthDTOs.AuthResponse registrar(AuthDTOs.RegisterRequest req) {
        if (req.usuario() == null || req.usuario().isBlank() || req.password() == null || req.password().isBlank())
            throw new IllegalArgumentException("Usuario y contraseña son obligatorios");
        if (repo.existsByUsuario(req.usuario()))
            throw new IllegalArgumentException("Ese usuario ya existe");

        Usuario u = new Usuario();
        u.setUsuario(req.usuario());
        u.setPassword(encoder.encode(req.password()));
        u.setRol(Usuario.Rol.PACIENTE);
        u.setNombreCompleto(req.nombreCompleto() != null && !req.nombreCompleto().isBlank()
                ? req.nombreCompleto() : req.usuario());
        u.setEmail(req.email());
        repo.save(u);

        String token = jwtUtil.generateToken(u.getUsuario(), u.getRol().name(), u.getId());
        return new AuthDTOs.AuthResponse(token, u.getUsuario(), u.getRol().name(), u.getNombreCompleto(), u.getId());
    }

    @Transactional(readOnly = true)
    public AuthDTOs.AuthResponse login(AuthDTOs.LoginRequest req) {
        Usuario u = repo.findByUsuario(req.usuario())
                .orElseThrow(() -> new IllegalArgumentException("Usuario o contraseña incorrectos"));
        if (!encoder.matches(req.password(), u.getPassword()))
            throw new IllegalArgumentException("Usuario o contraseña incorrectos");

        String token = jwtUtil.generateToken(u.getUsuario(), u.getRol().name(), u.getId());
        return new AuthDTOs.AuthResponse(token, u.getUsuario(), u.getRol().name(),
                u.getNombreCompleto() != null ? u.getNombreCompleto() : u.getUsuario(), u.getId());
    }
}
