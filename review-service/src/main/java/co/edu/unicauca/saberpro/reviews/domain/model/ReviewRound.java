package co.edu.unicauca.saberpro.reviews.domain.model;

import co.edu.unicauca.saberpro.reviews.domain.decision.Decision;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionOutcome;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionRule;
import co.edu.unicauca.saberpro.reviews.domain.decision.RoundResult;
import co.edu.unicauca.saberpro.reviews.domain.exception.ReviewException;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Agregado: una ronda de revisión de una pregunta (HU05). Si la pregunta se rechaza, el autor la
 * corrige y la vuelve a enviar, y eso abre la ronda siguiente; así queda el historial (RF-19).
 */
public class ReviewRound {

    private final UUID id;
    private final QuestionSnapshot question;
    private final int round;
    private final Instant createdAt;

    private ReviewStatus status;
    private List<Assignment> assignments;
    private String assignedBy;
    private Instant startedAt;
    private DecisionOutcome outcome;
    private String decisionReason;
    private String decisionRule;
    private Double averageScore;
    private String decidedBy;
    private Instant decidedAt;
    private long version;

    private ReviewRound(UUID id, QuestionSnapshot question, int round, Instant createdAt) {
        this.id = id;
        this.question = question;
        this.round = round;
        this.createdAt = createdAt;
    }

    public static ReviewRound open(QuestionSnapshot question, int round, Instant now) {
        ReviewRound r = new ReviewRound(UUID.randomUUID(), question, round, now);
        r.status = ReviewStatus.PENDIENTE_ASIGNACION;
        r.assignments = List.of();
        return r;
    }

    // ---------------------------------------------------------------- RF-16

    /** El administrador asigna los revisores. Ninguno puede ser el autor de la pregunta. */
    public void assign(List<Reviewer> reviewers, String adminLogin, ReviewPolicy policy, Instant now) {
        requireStatus(ReviewStatus.PENDIENTE_ASIGNACION, "Solo se asignan revisores a una ronda pendiente de asignación");
        if (reviewers == null || reviewers.size() < policy.minReviewers() || reviewers.size() > policy.maxReviewers()) {
            throw ReviewException.validation("Debe asignar entre " + policy.minReviewers() + " y "
                    + policy.maxReviewers() + " revisores");
        }
        Set<UUID> seen = new HashSet<>();
        for (Reviewer r : reviewers) {
            if (r.id().equals(question.authorId())) {
                throw ReviewException.validation("El autor de la pregunta (" + r.login() + ") no puede revisarla");
            }
            if (!seen.add(r.id())) {
                throw ReviewException.validation("El revisor " + r.login() + " está repetido");
            }
        }
        this.assignments = reviewers.stream().map(r -> new Assignment(r, now, null)).toList();
        this.assignedBy = adminLogin;
        this.startedAt = now;
        this.status = ReviewStatus.EN_CURSO;
    }

    // ---------------------------------------------------------------- RF-17 y RF-18

    /**
     * Registra la evaluación de un revisor. Cuando llega la última, aplica la cadena de reglas.
     *
     * @return la decisión si con esta evaluación se cerró la ronda (o quedó para el admin)
     */
    public Optional<Decision> submitEvaluation(Reviewer reviewer, Evaluation evaluation, EvaluationForm form,
                                               DecisionRule rules) {
        requireStatus(ReviewStatus.EN_CURSO, "La ronda no está recibiendo evaluaciones");
        int index = indexOf(reviewer.id());
        if (index < 0) {
            throw ReviewException.forbidden("No está asignado a esta revisión");
        }
        if (assignments.get(index).isDone()) {
            throw ReviewException.conflict("Ya envió su evaluación para esta ronda");
        }
        List<String> errors = form.validate(evaluation.scores());
        if (!errors.isEmpty()) {
            throw ReviewException.validation(String.join("; ", errors));
        }
        if (evaluation.verdict() == null) {
            throw ReviewException.validation("Debe indicar si aprueba o rechaza la pregunta");
        }
        if (evaluation.verdict() == Verdict.RECHAZA && evaluation.observations().isEmpty()) {
            throw ReviewException.validation("Si rechaza debe dejar al menos una observación para el autor");
        }
        List<Assignment> copy = new ArrayList<>(assignments);
        copy.set(index, copy.get(index).withEvaluation(evaluation));
        this.assignments = List.copyOf(copy);

        if (!allEvaluated()) {
            return Optional.empty();
        }
        Decision decision = rules.decide(new RoundResult(form, evaluations()));
        this.averageScore = decision.averageScore();
        this.decisionRule = decision.rule();
        this.decisionReason = decision.reason();
        if (decision.outcome() == DecisionOutcome.PENDIENTE_ADMIN) {
            this.status = ReviewStatus.PENDIENTE_DECISION;
        } else {
            close(decision.outcome(), "reglas automáticas", evaluation.submittedAt());
        }
        return Optional.of(decision);
    }

    // ---------------------------------------------------------------- RF-20, desempate

    public void decideManually(boolean approve, String reason, String adminLogin, Instant now) {
        requireStatus(ReviewStatus.PENDIENTE_DECISION, "Esta ronda no está esperando la decisión del administrador");
        if (!approve && (reason == null || reason.isBlank())) {
            throw ReviewException.validation("Para rechazar debe escribir el motivo");
        }
        this.decisionRule = "DECISION_ADMIN";
        this.decisionReason = reason == null || reason.isBlank() ? "Aprobada por el administrador" : reason.trim();
        close(approve ? DecisionOutcome.APROBADA : DecisionOutcome.RECHAZADA, adminLogin, now);
    }

    private void close(DecisionOutcome result, String by, Instant now) {
        this.outcome = result;
        this.status = result == DecisionOutcome.APROBADA ? ReviewStatus.APROBADA : ReviewStatus.RECHAZADA;
        this.decidedBy = by;
        this.decidedAt = now;
    }

    // ---------------------------------------------------------------- consultas

    public boolean isAssigned(UUID reviewerId) {
        return indexOf(reviewerId) >= 0;
    }

    public boolean isPendingFor(UUID reviewerId) {
        int i = indexOf(reviewerId);
        return status == ReviewStatus.EN_CURSO && i >= 0 && !assignments.get(i).isDone();
    }

    public boolean allEvaluated() {
        return !assignments.isEmpty() && assignments.stream().allMatch(Assignment::isDone);
    }

    public List<Evaluation> evaluations() {
        return assignments.stream().filter(Assignment::isDone).map(Assignment::evaluation).toList();
    }

    public List<String> reviewerLogins() {
        return assignments.stream().map(a -> a.reviewer().login()).toList();
    }

    private int indexOf(UUID reviewerId) {
        for (int i = 0; i < assignments.size(); i++) {
            if (assignments.get(i).reviewer().id().equals(reviewerId)) {
                return i;
            }
        }
        return -1;
    }

    private void requireStatus(ReviewStatus expected, String message) {
        if (status != expected) {
            throw ReviewException.conflict(message + " (estado actual: " + status.displayName() + ")");
        }
    }

    // ---------------------------------------------------------------- persistencia

    public static ReviewRound restore(Data d) {
        ReviewRound r = new ReviewRound(d.id(), d.question(), d.round(), d.createdAt());
        r.status = d.status();
        r.assignments = List.copyOf(d.assignments());
        r.assignedBy = d.assignedBy();
        r.startedAt = d.startedAt();
        r.outcome = d.outcome();
        r.decisionReason = d.decisionReason();
        r.decisionRule = d.decisionRule();
        r.averageScore = d.averageScore();
        r.decidedBy = d.decidedBy();
        r.decidedAt = d.decidedAt();
        r.version = d.version();
        return r;
    }

    public Data toData() {
        return new Data(id, question, round, status, assignments, assignedBy, createdAt, startedAt, outcome,
                decisionReason, decisionRule, averageScore, decidedBy, decidedAt, version);
    }

    public record Data(UUID id, QuestionSnapshot question, int round, ReviewStatus status, List<Assignment> assignments,
                       String assignedBy, Instant createdAt, Instant startedAt, DecisionOutcome outcome,
                       String decisionReason, String decisionRule, Double averageScore, String decidedBy,
                       Instant decidedAt, long version) {
    }

    public UUID getId() { return id; }
    public QuestionSnapshot getQuestion() { return question; }
    public int getRound() { return round; }
    public ReviewStatus getStatus() { return status; }
    public List<Assignment> getAssignments() { return assignments; }
    public String getAssignedBy() { return assignedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public DecisionOutcome getOutcome() { return outcome; }
    public String getDecisionReason() { return decisionReason; }
    public String getDecisionRule() { return decisionRule; }
    public Double getAverageScore() { return averageScore; }
    public String getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public long getVersion() { return version; }
}
