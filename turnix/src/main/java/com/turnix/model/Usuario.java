package com.turnix.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios", uniqueConstraints = @UniqueConstraint(columnNames = "usuario"))
@Getter
@Setter
public class Usuario {

    public enum Rol { PACIENTE, MEDICO, ADMIN, SUPERVISOR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String usuario;

    /** Hash BCrypt, nunca texto plano. */
    @Column(nullable = false, length = 200)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol = Rol.PACIENTE;

    @Column(name = "nombre_completo", length = 150)
    private String nombreCompleto;

    @Column(length = 150)
    private String email;

    /** Foto de perfil (BLOB en MySQL = LONGBLOB). */
    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "foto_perfil", columnDefinition = "LONGBLOB")
    private byte[] fotoPerfil;

    @Column(name = "foto_mime", length = 50)
    private String fotoMime;

    @Column(name = "suma_valoraciones", nullable = false)
    private Double sumaValoraciones = 0.0;

    @Column(name = "total_votos", nullable = false)
    private Integer totalVotos = 0;

    /** Verificación por email para pacientes. Los médicos/admins se seedean como verificados. */
    @Column(name = "email_verificado", nullable = false)
    private Boolean emailVerificado = false;

    @Column(name = "codigo_verificacion", length = 10)
    private String codigoVerificacion;

    @Column(name = "codigo_expiracion")
    private LocalDateTime codigoExpiracion;

    @Transient
    public double getMedia() {
        return totalVotos > 0 ? Math.round((sumaValoraciones / totalVotos) * 10.0) / 10.0 : 0.0;
    }
}
