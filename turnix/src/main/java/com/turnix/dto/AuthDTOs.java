package com.turnix.dto;

public class AuthDTOs {
    /** `rolEsperado` es opcional; si se envía, el backend comprueba que coincida con el rol del usuario. */
    public record LoginRequest(String usuario, String password, String rolEsperado) {}
    public record RegisterRequest(String usuario, String password, String nombreCompleto, String email) {}
    public record AuthResponse(String token, String usuario, String rol, String nombreCompleto, Long id) {}
    public record CambiarPerfilRequest(String nombreCompleto, String passwordActual, String passwordNueva) {}

    /** Respuesta del registro: NO devuelve token hasta que el usuario verifique el código. */
    public record RegisterResponse(String mensaje, String email) {}
    public record VerifyRequest(String email, String codigo) {}
    public record ResendRequest(String email) {}
}
