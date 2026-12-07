package co.edu.unicauca.saberpro.events.payload;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload de {@code RevisionCompletada} (v1).
 *
 * @param decision {@link #APROBADA} o {@link #RECHAZADA}
 * @param reason   resumen de las observaciones; obligatorio cuando se rechaza
 */
public record RevisionCompletadaEvent(
        UUID reviewId,
        UUID questionId,
        int round,
        String decision,
        String reason,
        Double averageScore,
        String decidedBy,
        Instant decidedAt) {

    public static final String APROBADA = "APROBADA";
    public static final String RECHAZADA = "RECHAZADA";

    public boolean approved() {
        return APROBADA.equals(decision);
    }
}
