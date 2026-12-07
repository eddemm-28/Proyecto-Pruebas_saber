package co.edu.unicauca.saberpro.reviews.infrastructure.persistence;

import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewRepository;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionOutcome;
import co.edu.unicauca.saberpro.reviews.domain.model.Assignment;
import co.edu.unicauca.saberpro.reviews.domain.model.Evaluation;
import co.edu.unicauca.saberpro.reviews.domain.model.Observation;
import co.edu.unicauca.saberpro.reviews.domain.model.QuestionSnapshot;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;
import co.edu.unicauca.saberpro.reviews.domain.model.Reviewer;
import co.edu.unicauca.saberpro.reviews.domain.model.Verdict;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity.AssignmentEntity;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity.ReviewRoundEntity;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.repository.ReviewRoundJpaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador de persistencia con JPA + PostgreSQL. La copia de la pregunta, los puntajes y las
 * observaciones se guardan como JSONB porque siempre se leen completos junto con la ronda.
 */
@Component
public class ReviewPersistenceAdapter implements ReviewRepository {

    private static final TypeReference<Map<String, Integer>> SCORES = new TypeReference<>() { };
    private static final TypeReference<List<Observation>> OBSERVATIONS = new TypeReference<>() { };

    private final ReviewRoundJpaRepository jpa;
    private final ObjectMapper json;

    public ReviewPersistenceAdapter(ReviewRoundJpaRepository jpa, ObjectMapper json) {
        this.jpa = jpa;
        this.json = json;
    }

    @Override
    public ReviewRound save(ReviewRound round) {
        ReviewRoundEntity e = jpa.findById(round.getId()).orElseGet(ReviewRoundEntity::new);
        copy(round.toData(), e);
        return toDomain(jpa.saveAndFlush(e));
    }

    @Override
    public Optional<ReviewRound> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<ReviewRound> findByStatus(ReviewStatus status) {
        return jpa.findByStatusOrderByCreatedAtAsc(status.name()).stream().map(this::toDomain).toList();
    }

    @Override
    public List<ReviewRound> findByQuestion(UUID questionId) {
        return jpa.findByQuestionIdOrderByRoundAsc(questionId).stream().map(this::toDomain).toList();
    }

    @Override
    public List<ReviewRound> findInProgressFor(UUID reviewerId) {
        return jpa.findInProgressFor(reviewerId).stream().map(this::toDomain).toList();
    }

    private void copy(ReviewRound.Data d, ReviewRoundEntity e) {
        e.id = d.id();
        e.questionId = d.question().questionId();
        e.questionCode = d.question().code();
        e.authorId = d.question().authorId();
        e.round = d.round();
        e.status = d.status().name();
        e.questionSnapshot = write(d.question());
        e.assignedBy = d.assignedBy();
        e.createdAt = d.createdAt();
        e.startedAt = d.startedAt();
        e.outcome = d.outcome() == null ? null : d.outcome().name();
        e.decisionReason = d.decisionReason();
        e.decisionRule = d.decisionRule();
        e.averageScore = d.averageScore();
        e.decidedBy = d.decidedBy();
        e.decidedAt = d.decidedAt();
        for (Assignment a : d.assignments()) {
            AssignmentEntity row = e.assignments.stream()
                    .filter(x -> x.reviewerId.equals(a.reviewer().id()))
                    .findFirst()
                    .orElseGet(() -> {
                        AssignmentEntity n = new AssignmentEntity();
                        e.assignments.add(n);
                        return n;
                    });
            row.reviewerId = a.reviewer().id();
            row.reviewerLogin = a.reviewer().login();
            row.assignedAt = a.assignedAt();
            Evaluation ev = a.evaluation();
            if (ev != null) {
                row.verdict = ev.verdict().name();
                row.scores = write(ev.scores());
                row.observations = write(ev.observations());
                row.averageScore = ev.average();
                row.submittedAt = ev.submittedAt();
            }
        }
    }

    private ReviewRound toDomain(ReviewRoundEntity e) {
        List<Assignment> assignments = e.assignments.stream().map(a -> new Assignment(
                new Reviewer(a.reviewerId, a.reviewerLogin), a.assignedAt,
                a.submittedAt == null ? null : new Evaluation(read(a.scores, SCORES), Verdict.valueOf(a.verdict),
                        read(a.observations, OBSERVATIONS), a.submittedAt))).toList();
        return ReviewRound.restore(new ReviewRound.Data(e.id, read(e.questionSnapshot, QuestionSnapshot.class),
                e.round, ReviewStatus.valueOf(e.status), assignments, e.assignedBy, e.createdAt, e.startedAt,
                e.outcome == null ? null : DecisionOutcome.valueOf(e.outcome), e.decisionReason, e.decisionRule,
                e.averageScore, e.decidedBy, e.decidedAt, e.version == null ? 0 : e.version));
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("No se pudo convertir a JSON", ex);
        }
    }

    private <T> T read(String value, Class<T> type) {
        try {
            return json.readValue(value, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("JSON inválido en review_rounds", ex);
        }
    }

    private <T> T read(String value, TypeReference<T> type) {
        try {
            return json.readValue(value, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("JSON inválido en review_assignments", ex);
        }
    }
}
