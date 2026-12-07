package co.edu.unicauca.saberpro.events.payload;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Payload de {@code PreguntaEnviadaARevision} (v1). Lleva el contenido completo para que el
 * review-service guarde su propia copia y no tenga que consultar al question-service.
 */
public record PreguntaEnviadaARevisionEvent(
        UUID questionId,
        String code,
        long version,
        UUID authorId,
        String authorLogin,
        String title,
        String type,
        String context,
        String statement,
        List<OptionPayload> options,
        String correctOption,
        String justification,
        String competence,
        String topic,
        String subtopic,
        String difficulty,
        Instant submittedAt) {

    public record OptionPayload(String label, String text) {
    }
}
