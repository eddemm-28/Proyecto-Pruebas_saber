package co.edu.unicauca.saberpro.reviews.application.dto;

import co.edu.unicauca.saberpro.reviews.domain.model.Reviewer;

import java.util.UUID;

/** Usuario autenticado que ejecuta el caso de uso (sale del JWT de Keycloak). */
public record Actor(UUID id, String login, String role) {

    public static final String ADMIN = "ADMINISTRADOR";
    public static final String REVISOR = "REVISOR";
    public static final String AUTOR = "AUTOR";

    public boolean isAdmin() {
        return ADMIN.equals(role);
    }

    public boolean isReviewer() {
        return REVISOR.equals(role);
    }

    public Reviewer asReviewer() {
        return new Reviewer(id, login);
    }
}
