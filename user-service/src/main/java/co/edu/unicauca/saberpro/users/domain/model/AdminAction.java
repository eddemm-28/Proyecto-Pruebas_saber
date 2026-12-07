package co.edu.unicauca.saberpro.users.domain.model;

import java.time.Instant;
import java.util.UUID;

/** Cambio que un administrador hizo sobre una cuenta (rol o estado). */
public record AdminAction(Long id, UUID targetUserId, UUID actorUserId, Type type, String oldValue, String newValue,
                          Instant occurredAt) {

    public enum Type { ROLE_CHANGED, ACTIVATED, INACTIVATED }

    public static AdminAction of(UUID target, UUID actor, Type type, String oldValue, String newValue) {
        return new AdminAction(null, target, actor, type, oldValue, newValue, Instant.now());
    }
}
