package co.edu.unicauca.saberpro.reviews.application.service;

import co.edu.unicauca.saberpro.reviews.application.dto.Actor;
import co.edu.unicauca.saberpro.reviews.application.dto.AuditEntry;
import co.edu.unicauca.saberpro.reviews.application.dto.EvaluationInput;
import co.edu.unicauca.saberpro.reviews.application.port.in.ReviewUseCases;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewAuditLog;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;
import co.edu.unicauca.saberpro.reviews.domain.model.Reviewer;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Patrón Decorator. Envuelve a {@link ReviewUseCases} (misma interfaz) y deja en la bitácora
 * cada acción que cambia algo: asignar, evaluar y decidir. Así el servicio no se llena de
 * código de auditoría y la auditoría se puede quitar o cambiar sin tocarlo.
 *
 * <p>Solo se registra lo que terminó bien; si la operación lanza excepción, la transacción
 * completa se revierte y no queda nada en la bitácora.</p>
 */
public class AuditingReviewUseCases implements ReviewUseCases {

    private final ReviewUseCases inner;
    private final ReviewAuditLog audit;
    private final Clock clock;

    public AuditingReviewUseCases(ReviewUseCases inner, ReviewAuditLog audit, Clock clock) {
        this.inner = inner;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public ReviewRound assign(UUID reviewId, List<Reviewer> reviewers, Actor actor, String correlationId) {
        ReviewRound r = inner.assign(reviewId, reviewers, actor, correlationId);
        log(reviewId, "ASIGNAR", actor, "Revisores: " + String.join(", ", r.reviewerLogins()));
        return r;
    }

    @Override
    public ReviewRound submitEvaluation(UUID reviewId, EvaluationInput input, Actor actor, String correlationId) {
        ReviewRound r = inner.submitEvaluation(reviewId, input, actor, correlationId);
        log(reviewId, "EVALUAR", actor, "Veredicto " + input.verdict() + ", "
                + (input.observations() == null ? 0 : input.observations().size()) + " observación(es)");
        if (r.getStatus() != ReviewStatus.EN_CURSO) {
            log(reviewId, "CERRAR_RONDA", actor, r.getStatus().displayName() + " por la regla "
                    + r.getDecisionRule() + String.format(Locale.ROOT, " (promedio %.2f)", r.getAverageScore()));
        }
        return r;
    }

    @Override
    public ReviewRound decide(UUID reviewId, boolean approve, String reason, Actor actor, String correlationId) {
        ReviewRound r = inner.decide(reviewId, approve, reason, actor, correlationId);
        log(reviewId, "DECIDIR", actor, (approve ? "Aprueba" : "Rechaza") + (reason == null ? "" : ": " + reason));
        return r;
    }

    private void log(UUID reviewId, String action, Actor actor, String detail) {
        audit.record(new AuditEntry(reviewId, action, actor.login(), detail, clock.instant()));
    }

    // ---- consultas: pasan derecho

    @Override
    public List<ReviewRound> byStatus(ReviewStatus status, Actor actor) {
        return inner.byStatus(status, actor);
    }

    @Override
    public List<ReviewRound> myPending(Actor actor) {
        return inner.myPending(actor);
    }

    @Override
    public ReviewRound get(UUID reviewId, Actor actor) {
        return inner.get(reviewId, actor);
    }

    @Override
    public EvaluationForm form(UUID reviewId, Actor actor) {
        return inner.form(reviewId, actor);
    }

    @Override
    public EvaluationForm formForType(String questionType) {
        return inner.formForType(questionType);
    }

    @Override
    public List<ReviewRound> history(UUID questionId, Actor actor) {
        return inner.history(questionId, actor);
    }

    @Override
    public List<AuditEntry> auditTrail(UUID reviewId, Actor actor) {
        return inner.auditTrail(reviewId, actor);
    }
}
