package co.edu.unicauca.saberpro.reviews.application.port.in;

import co.edu.unicauca.saberpro.reviews.application.dto.Actor;
import co.edu.unicauca.saberpro.reviews.application.dto.AuditEntry;
import co.edu.unicauca.saberpro.reviews.application.dto.EvaluationInput;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;
import co.edu.unicauca.saberpro.reviews.domain.model.Reviewer;

import java.util.List;
import java.util.UUID;

/** Puerto de entrada de la revisión por pares (HU05: RF-16 a RF-20). */
public interface ReviewUseCases {

    /** Bandeja del administrador: rondas en un estado (por defecto, pendientes de asignación). */
    List<ReviewRound> byStatus(ReviewStatus status, Actor actor);

    /** Bandeja del revisor: lo que tiene asignado y aún no ha evaluado. */
    List<ReviewRound> myPending(Actor actor);

    ReviewRound get(UUID reviewId, Actor actor);

    /** RF-16. */
    ReviewRound assign(UUID reviewId, List<Reviewer> reviewers, Actor actor, String correlationId);

    /** RF-17: formulario que le corresponde a la pregunta de esa ronda. */
    EvaluationForm form(UUID reviewId, Actor actor);

    EvaluationForm formForType(String questionType);

    /** RF-17, RF-18 y, cuando es la última evaluación, RF-20. */
    ReviewRound submitEvaluation(UUID reviewId, EvaluationInput input, Actor actor, String correlationId);

    /** RF-20: desempate del administrador. */
    ReviewRound decide(UUID reviewId, boolean approve, String reason, Actor actor, String correlationId);

    /** RF-19: todas las rondas de una pregunta, de la primera a la última. */
    List<ReviewRound> history(UUID questionId, Actor actor);

    /** Bitácora de una ronda; solo para el administrador. */
    List<AuditEntry> auditTrail(UUID reviewId, Actor actor);
}
