package co.edu.unicauca.saberpro.users.domain.model;

import java.time.Instant;
import java.util.UUID;

/** Intento de inicio de sesion, exitoso o no (RNF-09). */
public record LoginAttempt(Long id, UUID userId, String login, boolean success, FailureReason failureReason,
                           String ipAddress, String clientAgent, Instant occurredAt) {

    public enum FailureReason { BAD_CREDENTIALS, USER_INACTIVE, USER_NOT_FOUND }

    public static LoginAttempt success(UUID userId, String login, String ip, String agent) {
        return new LoginAttempt(null, userId, cut(login, 100), true, null, cut(ip, 64), cut(agent, 255), Instant.now());
    }

    public static LoginAttempt failure(UUID userId, String login, FailureReason reason, String ip, String agent) {
        return new LoginAttempt(null, userId, cut(login, 100), false, reason, cut(ip, 64), cut(agent, 255), Instant.now());
    }

    private static String cut(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
