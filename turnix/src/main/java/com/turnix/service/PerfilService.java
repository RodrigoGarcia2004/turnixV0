package com.turnix.service;

import com.turnix.dto.AuthDTOs;
import com.turnix.model.Usuario;
import com.turnix.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class PerfilService {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public PerfilService(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @Transactional
    public Usuario actualizarPerfil(Usuario u, AuthDTOs.CambiarPerfilRequest req) {
        if (req.passwordActual() == null || !encoder.matches(req.passwordActual(), u.getPassword()))
            throw new IllegalArgumentException("Contraseña actual incorrecta");
        if (req.nombreCompleto() != null && !req.nombreCompleto().isBlank())
            u.setNombreCompleto(req.nombreCompleto().trim());
        if (req.passwordNueva() != null && !req.passwordNueva().isBlank()) {
            if (req.passwordNueva().length() < 4)
                throw new IllegalArgumentException("La nueva contraseña debe tener al menos 4 caracteres");
            u.setPassword(encoder.encode(req.passwordNueva()));
        }
        return repo.save(u);
    }

    @Transactional
    public Usuario actualizarFoto(Usuario u, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Archivo vacío");
        if (file.getSize() > 4L * 1024 * 1024)
            throw new IllegalArgumentException("La foto no puede superar 4 MB");
        u.setFotoPerfil(file.getBytes());
        u.setFotoMime(file.getContentType() != null ? file.getContentType() : "image/jpeg");
        return repo.save(u);
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPorId(Long id) {
        return repo.findById(id).orElse(null);
    }
}
