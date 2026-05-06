package com.turnix.service;

import com.turnix.dto.AuthDTOs;
import com.turnix.model.Usuario;
import com.turnix.repository.UsuarioRepository;
import com.turnix.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom RNG = new SecureRandom();
    /** Validez del código de verificación: 10 minutos. */
    private static final long CODIGO_TTL_MINUTOS = 10;

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    public AuthService(UsuarioRepository repo, PasswordEncoder encoder, JwtUtil jwtUtil, EmailService emailService) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwtUtil = jwtUtil;
        this.emailService = emailService;
    }

    /** Registro de paciente. NO devuelve token: queda pendiente hasta verificar el email. */
    @Transactional
    public AuthDTOs.RegisterResponse registrar(AuthDTOs.RegisterRequest req) {
        if (req.usuario() == null || req.usuario().isBlank() || req.password() == null || req.password().isBlank())
            throw new IllegalArgumentException("Usuario y contraseña son obligatorios");
        if (req.email() == null || req.email().isBlank())
            throw new IllegalArgumentException("El email es obligatorio para pacientes");
        String email = req.email().trim().toLowerCase();
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new IllegalArgumentException("Email no válido");
        if (repo.existsByUsuario(req.usuario()))
            throw new IllegalArgumentException("Ese usuario ya existe");
        if (repo.existsByEmail(email))
            throw new IllegalArgumentException("Ya hay una cuenta registrada con ese email");

        String codigo = generarCodigo();

        Usuario u = new Usuario();
        u.setUsuario(req.usuario());
        u.setPassword(encoder.encode(req.password()));
        u.setRol(Usuario.Rol.PACIENTE);
        u.setNombreCompleto(req.nombreCompleto() != null && !req.nombreCompleto().isBlank()
                ? req.nombreCompleto() : req.usuario());
        u.setEmail(email);
        u.setEmailVerificado(false);
        u.setCodigoVerificacion(codigo);
        u.setCodigoExpiracion(LocalDateTime.now().plusMinutes(CODIGO_TTL_MINUTOS));
        repo.save(u);

        try {
            emailService.enviarCodigoVerificacion(email, u.getNombreCompleto(), codigo);
        } catch (RuntimeException e) {
            // Si falla el email, eliminamos el usuario a medio crear para que pueda reintentar.
            log.error("Fallo al enviar email de verificación; rollback usuario {}", u.getUsuario(), e);
            repo.delete(u);
            throw new IllegalArgumentException("No se pudo enviar el correo de verificación: " + e.getMessage());
        }

        return new AuthDTOs.RegisterResponse(
                "Te hemos enviado un código de 6 dígitos a " + email + ". Introdúcelo para activar tu cuenta.",
                email
        );
    }

    /** Valida credenciales y, si se envía `rolEsperado`, que coincida con el rol real. */
    @Transactional(readOnly = true)
    public AuthDTOs.AuthResponse login(AuthDTOs.LoginRequest req) {
        Usuario u = repo.findByUsuario(req.usuario())
                .orElseThrow(() -> new IllegalArgumentException("Usuario o contraseña incorrectos"));
        if (!encoder.matches(req.password(), u.getPassword()))
            throw new IllegalArgumentException("Usuario o contraseña incorrectos");

        // Separación estricta de portales
        if (req.rolEsperado() != null && !req.rolEsperado().isBlank()) {
            String esperado = req.rolEsperado().trim().toUpperCase();
            String real = u.getRol().name();
            boolean ok;
            if ("PACIENTE".equals(esperado)) {
                ok = "PACIENTE".equals(real);
                if (!ok) throw new IllegalArgumentException("Esta cuenta no es de paciente. Usa el portal correspondiente.");
            } else if ("MEDICO".equals(esperado)) {
                ok = "MEDICO".equals(real) || "ADMIN".equals(real) || "SUPERVISOR".equals(real);
                if (!ok) throw new IllegalArgumentException("Esta cuenta no es de personal médico. Usa el portal de paciente.");
            }
        }

        // Los pacientes deben tener el email verificado
        if (u.getRol() == Usuario.Rol.PACIENTE && !Boolean.TRUE.equals(u.getEmailVerificado())) {
            throw new IllegalArgumentException("Cuenta pendiente de verificación. Revisa tu email e introduce el código.");
        }

        String token = jwtUtil.generateToken(u.getUsuario(), u.getRol().name(), u.getId());
        return new AuthDTOs.AuthResponse(token, u.getUsuario(), u.getRol().name(),
                u.getNombreCompleto() != null ? u.getNombreCompleto() : u.getUsuario(), u.getId());
    }

    /** Verifica el código enviado por email y activa la cuenta. Devuelve token de sesión. */
    @Transactional
    public AuthDTOs.AuthResponse verificar(AuthDTOs.VerifyRequest req) {
        if (req.email() == null || req.codigo() == null)
            throw new IllegalArgumentException("Email y código son obligatorios");
        Usuario u = repo.findByEmail(req.email().trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("No encontramos una cuenta con ese email"));
        if (Boolean.TRUE.equals(u.getEmailVerificado())) {
            // Ya verificado: simplemente devolvemos token
            String t = jwtUtil.generateToken(u.getUsuario(), u.getRol().name(), u.getId());
            return new AuthDTOs.AuthResponse(t, u.getUsuario(), u.getRol().name(),
                    u.getNombreCompleto() != null ? u.getNombreCompleto() : u.getUsuario(), u.getId());
        }
        if (u.getCodigoVerificacion() == null || u.getCodigoExpiracion() == null)
            throw new IllegalArgumentException("No hay un código activo. Solicita reenviar el código.");
        if (LocalDateTime.now().isAfter(u.getCodigoExpiracion()))
            throw new IllegalArgumentException("El código ha caducado. Solicita uno nuevo.");
        if (!u.getCodigoVerificacion().equals(req.codigo().trim()))
            throw new IllegalArgumentException("Código incorrecto");

        u.setEmailVerificado(true);
        u.setCodigoVerificacion(null);
        u.setCodigoExpiracion(null);
        repo.save(u);

        String token = jwtUtil.generateToken(u.getUsuario(), u.getRol().name(), u.getId());
        return new AuthDTOs.AuthResponse(token, u.getUsuario(), u.getRol().name(),
                u.getNombreCompleto() != null ? u.getNombreCompleto() : u.getUsuario(), u.getId());
    }

    /** Genera un nuevo código y reenvía el email. */
    @Transactional
    public AuthDTOs.RegisterResponse reenviarCodigo(AuthDTOs.ResendRequest req) {
        if (req.email() == null || req.email().isBlank())
            throw new IllegalArgumentException("Email obligatorio");
        String email = req.email().trim().toLowerCase();
        Usuario u = repo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("No encontramos una cuenta con ese email"));
        if (Boolean.TRUE.equals(u.getEmailVerificado()))
            throw new IllegalArgumentException("Esta cuenta ya está verificada");

        String codigo = generarCodigo();
        u.setCodigoVerificacion(codigo);
        u.setCodigoExpiracion(LocalDateTime.now().plusMinutes(CODIGO_TTL_MINUTOS));
        repo.save(u);

        emailService.enviarCodigoVerificacion(email, u.getNombreCompleto(), codigo);
        return new AuthDTOs.RegisterResponse("Te hemos reenviado un nuevo código a " + email, email);
    }

    private static String generarCodigo() {
        // 6 dígitos, con ceros a la izquierda
        int n = RNG.nextInt(1_000_000);
        return String.format("%06d", n);
    }
}
