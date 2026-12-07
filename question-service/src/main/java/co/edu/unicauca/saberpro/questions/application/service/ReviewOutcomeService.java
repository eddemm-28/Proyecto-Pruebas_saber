package co.edu.unicauca.saberpro.questions.application.service;

import co.edu.unicauca.saberpro.questions.application.dto.Actor;
import co.edu.unicauca.saberpro.questions.application.port.in.ReviewOutcomeSync;
import co.edu.unicauca.saberpro.questions.application.port.out.ProcessedEventStore;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionAction;
import co.edu.unicauca.saberpro.questions.domain.state.QuestionStatus;

import java.util.UUID;

/**
 * Aplica sobre la pregunta lo que decidió el review-service. Es idempotente (tabla
 * processed_events) y tolera que la pregunta ya no esté en el estado esperado, por ejemplo si
 * un administrador la archivó mientras se revisaba: en ese caso el evento se descarta.
 */
public class ReviewOutcomeService implements ReviewOutcomeSync {

    static final String ACTOR = "review-service";

    private final QuestionService questions;
    private final ProcessedEventStore processed;

    public ReviewOutcomeService(QuestionService questions, ProcessedEventStore processed) {
        this.questions = questions;
        this.processed = processed;
    }

    @Override
    public boolean onReviewStarted(UUID eventId, UUID questionId, int round, String assignedBy, String correlationId) {
        if (!processed.markProcessed(eventId, "RevisionIniciada")) {
            return false;
        }
        Question q = questions.find(questionId);
        if (q.getStatus() != QuestionStatus.PENDIENTE_REVISION) {
            return false;
        }
        questions.applyTransition(q, QuestionAction.START_REVIEW,
                "Ronda " + round + " de revisión asignada por " + assignedBy, Actor.system(ACTOR), correlationId);
        return true;
    }

    @Override
    public boolean onReviewCompleted(UUID eventId, UUID questionId, boolean approved, String reason, String decidedBy,
                                     String correlationId) {
        if (!processed.markProcessed(eventId, "RevisionCompletada")) {
            return false;
        }
        Question q = questions.find(questionId);
        Actor reviewer = Actor.system(ACTOR);
        if (q.getStatus() == QuestionStatus.PENDIENTE_REVISION) {
            // Las colas de apertura y cierre se consumen en paralelo. Un cierre implica apertura.
            q = questions.applyTransition(q, QuestionAction.START_REVIEW,
                    "Inicio confirmado por el cierre de la revisión", reviewer, correlationId);
        }
        if (q.getStatus() != QuestionStatus.EN_REVISION) {
            return false;
        }
        String comment = (reason == null || reason.isBlank())
                ? (approved ? "Aprobada por revisión por pares" : "Rechazada por revisión por pares")
                : reason;
        questions.applyTransition(q, approved ? QuestionAction.APPROVE : QuestionAction.REJECT,
                comment + " (decide: " + decidedBy + ")", reviewer, correlationId);
        return true;
    }
}
