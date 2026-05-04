package com.turnix.dto;

public class AuthDTOs {
    public record LoginRequest(String usuario, String password) {}
    public record RegisterRequest(String usuario, String password, String nombreCompleto, String email) {}
    public record AuthResponse(String token, String usuario, String rol, String nombreCompleto, Long id) {}
    public record CambiarPerfilRequest(String nombreCompleto, String passwordActual, String passwordNueva) {}
}
