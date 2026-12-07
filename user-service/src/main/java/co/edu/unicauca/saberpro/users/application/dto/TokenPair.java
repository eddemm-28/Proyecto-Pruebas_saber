package co.edu.unicauca.saberpro.users.application.dto;

import java.time.Instant;

/** Tokens que entrega el proveedor de identidad. refreshToken puede ser null si el IdP no lo soporta. */
public record TokenPair(String accessToken, String refreshToken, long expiresInSeconds, Instant expiresAt) {
}
