package co.edu.unicauca.saberpro.reviews.domain.model;

import java.time.Instant;

/** Un revisor asignado a una ronda. {@code evaluation} es nulo mientras no haya respondido. */
public record Assignment(Reviewer reviewer, Instant assignedAt, Evaluation evaluation) {

    public boolean isDone() {
        return evaluation != null;
    }

    Assignment withEvaluation(Evaluation e) {
        return new Assignment(reviewer, assignedAt, e);
    }
}
