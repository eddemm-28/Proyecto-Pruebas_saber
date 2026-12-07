package co.edu.unicauca.saberpro.questions.application.dto;

import co.edu.unicauca.saberpro.questions.domain.policy.QuestionPermissions;

import java.util.UUID;

/** Quién ejecuta el caso de uso: un usuario autenticado o el propio sistema. */
public record Actor(UUID id, String login, String role) {

    /** Id fijo para lo que hace el sistema (la columna changed_by no admite nulos). */
    public static final UUID SYSTEM_ID = new UUID(0L, 0L);

    public static Actor system(String login) {
        return new Actor(SYSTEM_ID, login, QuestionPermissions.SISTEMA);
    }
}
