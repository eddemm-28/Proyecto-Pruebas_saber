package co.edu.unicauca.saberpro.reviews.application.port.in;

import co.edu.unicauca.saberpro.reviews.domain.model.QuestionSnapshot;

import java.util.UUID;

/** Puerto de entrada para el evento PreguntaEnviadaARevision. */
public interface SubmissionSync {

    /** @return {@code false} si el evento ya se había procesado o ya hay una ronda abierta */
    boolean onQuestionSubmitted(UUID eventId, QuestionSnapshot question);
}
