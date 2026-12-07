package co.edu.unicauca.saberpro.reviews.infrastructure.web.dto;

import co.edu.unicauca.saberpro.reviews.application.dto.Actor;
import co.edu.unicauca.saberpro.reviews.application.dto.AuditEntry;
import co.edu.unicauca.saberpro.reviews.application.dto.EvaluationInput;
import co.edu.unicauca.saberpro.reviews.domain.form.Criterion;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.model.Assignment;
import co.edu.unicauca.saberpro.reviews.domain.model.Observation;
import co.edu.unicauca.saberpro.reviews.domain.model.QuestionSnapshot;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.Reviewer;
import co.edu.unicauca.saberpro.reviews.domain.model.Verdict;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** DTOs REST del review-service. */
public final class ReviewDtos {

    private ReviewDtos() {
    }

    // ---------------------------------------------------------------- entrada

    public record ReviewerRef(UUID id, String login) {
        public Reviewer toReviewer() {
            return new Reviewer(id, login);
        }
    }

    public record AssignRequest(List<ReviewerRef> reviewers) {
        public List<Reviewer> toReviewers() {
            return reviewers == null ? List.of() : reviewers.stream().map(ReviewerRef::toReviewer).toList();
        }
    }

    public record ObservationRequest(String field, String severity, String text) {
        Observation toObservation() {
            return new Observation(field == null ? null : Observation.Field.valueOf(field.trim().toUpperCase()),
                    severity == null ? null : Observation.Severity.valueOf(severity.trim().toUpperCase()), text);
        }
    }

    public record EvaluationRequest(Map<String, Integer> scores, String verdict, List<ObservationRequest> observations) {
        public EvaluationInput toInput() {
            return new EvaluationInput(scores,
                    verdict == null ? null : Verdict.valueOf(verdict.trim().toUpperCase()),
                    observations == null ? List.of() : observations.stream().map(ObservationRequest::toObservation).toList());
        }
    }

    public record DecisionRequest(boolean approve, String reason) {
    }

    // ---------------------------------------------------------------- salida

    public record ReviewSummary(UUID id, UUID questionId, String questionCode, String questionTitle,
                                String questionType, int round, String status, String statusName,
                                List<String> reviewers, int pendingEvaluations, String assignedBy,
                                Instant createdAt, Instant startedAt) {
        public static ReviewSummary from(ReviewRound r, Actor viewer) {
            return new ReviewSummary(r.getId(), r.getQuestion().questionId(), r.getQuestion().code(),
                    r.getQuestion().title(), r.getQuestion().type(), r.getRound(), r.getStatus().name(),
                    r.getStatus().displayName(), reviewerLabels(r, viewer),
                    (int) r.getAssignments().stream().filter(a -> !a.isDone()).count(), r.getAssignedBy(),
                    r.getCreatedAt(), r.getStartedAt());
        }
    }

    public record EvaluationView(String reviewer, String verdict, Map<String, Integer> scores, double average,
                                 List<Observation> observations, Instant submittedAt) {
    }

    public record DecisionView(String outcome, String reason, String rule, Double averageScore, String decidedBy,
                               Instant decidedAt) {
    }

    public record ReviewDetail(ReviewSummary summary, QuestionSnapshot question, List<EvaluationView> evaluations,
                               DecisionView decision) {

        /**
         * Revisión a ciegas: el autor no ve quién lo evaluó y un revisor no ve las evaluaciones de
         * los demás mientras la ronda esté abierta, para no sesgarlo.
         */
        public static ReviewDetail from(ReviewRound r, Actor viewer) {
            List<EvaluationView> evaluations = new ArrayList<>();
            List<String> labels = reviewerLabels(r, viewer);
            for (int i = 0; i < r.getAssignments().size(); i++) {
                Assignment a = r.getAssignments().get(i);
                boolean own = a.reviewer().id().equals(viewer.id());
                boolean visible = viewer.isAdmin() || own || r.getStatus().isClosed();
                if (a.isDone() && visible) {
                    evaluations.add(new EvaluationView(labels.get(i), a.evaluation().verdict().name(),
                            a.evaluation().scores(), a.evaluation().average(), a.evaluation().observations(),
                            a.evaluation().submittedAt()));
                }
            }
            DecisionView decision = r.getDecisionRule() == null ? null
                    : new DecisionView(r.getOutcome() == null ? null : r.getOutcome().name(), r.getDecisionReason(),
                    r.getDecisionRule(), r.getAverageScore(), r.getDecidedBy(), r.getDecidedAt());
            return new ReviewDetail(ReviewSummary.from(r, viewer), r.getQuestion(), evaluations, decision);
        }
    }

    public record CriterionView(String code, String description, boolean critical) {
        static CriterionView from(Criterion c) {
            return new CriterionView(c.code(), c.description(), c.critical());
        }
    }

    public record FormView(String questionType, String name, int minScore, int maxScore, int criticalFailScore,
                           List<CriterionView> criteria, List<String> observationFields, List<String> severities) {
        public static FormView from(EvaluationForm f) {
            return new FormView(f.questionType(), f.name(), EvaluationForm.MIN_SCORE, EvaluationForm.MAX_SCORE,
                    EvaluationForm.CRITICAL_FAIL_SCORE, f.criteria().stream().map(CriterionView::from).toList(),
                    Arrays.stream(Observation.Field.values()).map(Enum::name).toList(),
                    Arrays.stream(Observation.Severity.values()).map(Enum::name).toList());
        }
    }

    public record RoundHistory(int round, String status, String statusName, Instant createdAt, Instant decidedAt,
                               DecisionView decision, List<EvaluationView> evaluations) {
        public static RoundHistory from(ReviewRound r, Actor viewer) {
            ReviewDetail d = ReviewDetail.from(r, viewer);
            return new RoundHistory(r.getRound(), r.getStatus().name(), r.getStatus().displayName(), r.getCreatedAt(),
                    r.getDecidedAt(), d.decision(), d.evaluations());
        }
    }

    public record AuditView(String action, String actor, String detail, Instant at) {
        public static AuditView from(AuditEntry e) {
            return new AuditView(e.action(), e.actorLogin(), e.detail(), e.at());
        }
    }

    private static List<String> reviewerLabels(ReviewRound r, Actor viewer) {
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < r.getAssignments().size(); i++) {
            Reviewer rev = r.getAssignments().get(i).reviewer();
            boolean showName = viewer.isAdmin() || rev.id().equals(viewer.id());
            labels.add(showName ? rev.login() : "Revisor " + (i + 1));
        }
        return labels;
    }
}
