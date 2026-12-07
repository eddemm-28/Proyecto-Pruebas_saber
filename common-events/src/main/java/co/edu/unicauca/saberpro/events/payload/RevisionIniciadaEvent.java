package co.edu.unicauca.saberpro.events.payload;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Payload de {@code RevisionIniciada} (v1): el administrador asignó revisores a una ronda. */
public record RevisionIniciadaEvent(
        UUID reviewId,
        UUID questionId,
        int round,
        List<String> reviewers,
        String assignedBy,
        Instant startedAt) {
}
