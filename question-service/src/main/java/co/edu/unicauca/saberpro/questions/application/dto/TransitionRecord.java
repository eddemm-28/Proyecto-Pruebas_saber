package co.edu.unicauca.saberpro.questions.application.dto;

import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;

import java.time.Instant;
import java.util.UUID;

/** RF-30: una transición de estado. {@code from} es nulo en la creación. */
public record TransitionRecord(Long id, UUID questionId, QuestionStatus from, QuestionStatus to, UUID changedById,
                               String changedBy, String comment, Instant changedAt) {

    public static TransitionRecord of(UUID questionId, QuestionStatus from, QuestionStatus to, Actor actor, String comment) {
        String c = comment == null || comment.isBlank() ? null
                : (comment.length() > 1000 ? comment.substring(0, 1000) : comment.trim());
        return new TransitionRecord(null, questionId, from, to, actor.id(), actor.login(), c, Instant.now());
    }
}
