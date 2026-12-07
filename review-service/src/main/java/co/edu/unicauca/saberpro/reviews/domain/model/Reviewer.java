package co.edu.unicauca.saberpro.reviews.domain.model;

import java.util.UUID;

/** Un revisor tal como lo identifica Keycloak: id (sub) y login. */
public record Reviewer(UUID id, String login) {

    public Reviewer {
        if (id == null || login == null || login.isBlank()) {
            throw new IllegalArgumentException("El revisor necesita id y login");
        }
    }
}
