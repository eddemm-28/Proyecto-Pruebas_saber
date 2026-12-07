package co.edu.unicauca.saberpro.reviews.application.service;

import co.edu.unicauca.saberpro.reviews.application.dto.Actor;
import co.edu.unicauca.saberpro.reviews.application.dto.AuditEntry;
import co.edu.unicauca.saberpro.reviews.application.dto.EvaluationInput;
import co.edu.unicauca.saberpro.reviews.application.port.in.ReviewUseCases;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewAuditLog;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewEventPublisher;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewRepository;
import co.edu.unicauca.saberpro.reviews.domain.decision.Decision;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionOutcome;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionRule;
import co.edu.unicauca.saberpro.reviews.domain.exception.ReviewException;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForms;
import co.edu.unicauca.saberpro.reviews.domain.model.Evaluation;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewPolicy;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;
import co.edu.unicauca.saberpro.reviews.domain.model.Reviewer;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Casos de uso de la revisión por pares. Sin Spring: se arma en ReviewBeans. */
public class ReviewService implements ReviewUseCases {

    private final ReviewRepository reviews;
    private final ReviewEventPublisher events;
    private final ReviewAuditLog audit;
    private final EvaluationForms forms;
    private final DecisionRule rules;
    private final ReviewPolicy policy;
    private final Clock clock;

    public ReviewService(ReviewRepository reviews, ReviewEventPublisher events, ReviewAuditLog audit,
                         EvaluationForms forms, DecisionRule rules, ReviewPolicy policy, Clock clock) {
        this.reviews = reviews;
        this.events = events;
        this.audit = audit;
        this.forms = forms;
        this.rules = rules;
        this.policy = policy;
        this.clock = clock;
    }

    @Override
    public List<ReviewRound> byStatus(ReviewStatus status, Actor actor) {
        requireAdmin(actor);
        return reviews.findByStatus(status == null ? ReviewStatus.PENDIENTE_ASIGNACION : status);
    }

    @Override
    public List<ReviewRound> myPending(Actor actor) {
        if (!actor.isReviewer()) {
            throw ReviewException.forbidden("Solo los revisores tienen bandeja de evaluaciones");
        }
        return reviews.findInProgressFor(actor.id()).stream().filter(r -> r.isPendingFor(actor.id())).toList();
    }

    @Override
    public ReviewRound get(UUID reviewId, Actor actor) {
        ReviewRound r = find(reviewId);
        boolean author = r.getQuestion().authorId().equals(actor.id());
        if (!actor.isAdmin() && !r.isAssigned(actor.id()) && !author) {
            throw ReviewException.forbidden("No participa en esta revisión");
        }
        return r;
    }

    @Override
    public ReviewRound assign(UUID reviewId, List<Reviewer> reviewers, Actor actor, String correlationId) {
        requireAdmin(actor);
        ReviewRound r = find(reviewId);
        r.assign(reviewers, actor.login(), policy, now());
        ReviewRound saved = reviews.save(r);
        events.started(saved, correlationId);
        return saved;
    }

    @Override
    public EvaluationForm form(UUID reviewId, Actor actor) {
        ReviewRound r = find(reviewId);
        if (!actor.isAdmin() && !r.isAssigned(actor.id())) {
            throw ReviewException.forbidden("No está asignado a esta revisión");
        }
        return forms.forType(r.getQuestion().type());
    }

    @Override
    public EvaluationForm formForType(String questionType) {
        return forms.forType(questionType);
    }

    @Override
    public ReviewRound submitEvaluation(UUID reviewId, EvaluationInput input, Actor actor, String correlationId) {
        if (!actor.isReviewer()) {
            throw ReviewException.forbidden("Solo un revisor puede diligenciar el formulario");
        }
        ReviewRound r = find(reviewId);
        EvaluationForm form = forms.forType(r.getQuestion().type());
        Evaluation evaluation = new Evaluation(input.scores() == null ? Map.of() : input.scores(),
                input.verdict(), input.observations(), now());
        Optional<Decision> decision = r.submitEvaluation(actor.asReviewer(), evaluation, form, rules);
        ReviewRound saved = reviews.save(r);
        if (decision.isPresent() && decision.get().outcome() != DecisionOutcome.PENDIENTE_ADMIN) {
            events.completed(saved, correlationId);
        }
        return saved;
    }

    @Override
    public ReviewRound decide(UUID reviewId, boolean approve, String reason, Actor actor, String correlationId) {
        requireAdmin(actor);
        ReviewRound r = find(reviewId);
        r.decideManually(approve, reason, actor.login(), now());
        ReviewRound saved = reviews.save(r);
        events.completed(saved, correlationId);
        return saved;
    }

    @Override
    public List<ReviewRound> history(UUID questionId, Actor actor) {
        List<ReviewRound> rounds = reviews.findByQuestion(questionId);
        if (rounds.isEmpty()) {
            return rounds;
        }
        boolean author = rounds.get(0).getQuestion().authorId().equals(actor.id());
        if (!actor.isAdmin() && !actor.isReviewer() && !author) {
            throw ReviewException.forbidden("Solo el autor, los revisores y el administrador ven este historial");
        }
        return rounds;
    }

    @Override
    public List<AuditEntry> auditTrail(UUID reviewId, Actor actor) {
        requireAdmin(actor);
        find(reviewId);
        return audit.entriesOf(reviewId);
    }

    private ReviewRound find(UUID id) {
        return reviews.findById(id).orElseThrow(() -> ReviewException.notFound("No existe la revisión " + id));
    }

    private static void requireAdmin(Actor actor) {
        if (!actor.isAdmin()) {
            throw ReviewException.forbidden("Solo el administrador puede hacer esto");
        }
    }

    private Instant now() {
        return clock.instant();
    }
}
