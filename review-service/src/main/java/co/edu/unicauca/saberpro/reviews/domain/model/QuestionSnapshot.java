package co.edu.unicauca.saberpro.reviews.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * Copia de la pregunta en el momento en que se envió a revisión. El review-service no consulta
 * al question-service: trabaja con esta copia, que llega en el evento PreguntaEnviadaARevision.
 */
public record QuestionSnapshot(
        UUID questionId,
        String code,
        long version,
        UUID authorId,
        String authorLogin,
        String title,
        String type,
        String context,
        String statement,
        List<Option> options,
        String correctOption,
        String justification,
        String competence,
        String topic,
        String subtopic,
        String difficulty) {

    public record Option(String label, String text) {
    }
}
