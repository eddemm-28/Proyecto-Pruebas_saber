package co.edu.unicauca.saberpro.security;

import java.util.Optional;

/** Roles de la aplicacion (RF-03). Son los mismos nombres que los realm roles de Keycloak. */
public enum AppRole {
    ADMINISTRADOR,
    AUTOR,
    REVISOR,
    DOCENTE,
    ESTUDIANTE;

    public static Optional<AppRole> tryParse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(AppRole.valueOf(value.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
