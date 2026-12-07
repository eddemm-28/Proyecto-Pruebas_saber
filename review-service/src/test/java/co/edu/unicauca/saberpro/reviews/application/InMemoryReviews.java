package co.edu.unicauca.saberpro.reviews.application;

import co.edu.unicauca.saberpro.reviews.application.dto.AuditEntry;
import co.edu.unicauca.saberpro.reviews.application.port.out.ProcessedEventStore;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewAuditLog;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewEventPublisher;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewRepository;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Dobles en memoria de los puertos de salida del review-service. */
public class InMemoryReviews implements ReviewRepository, ReviewEventPublisher, ReviewAuditLog, ProcessedEventStore {

    public final Map<UUID, ReviewRound.Data> rows = new LinkedHashMap<>();
    public final List<String> events = new ArrayList<>();
    public final List<AuditEntry> audit = new ArrayList<>();
    private final Set<UUID> processed = new HashSet<>();

    @Override
    public ReviewRound save(ReviewRound round) {
        rows.put(round.getId(), round.toData());
        return ReviewRound.restore(round.toData());
    }

    @Override
    public Optional<ReviewRound> findById(UUID id) {
        return Optional.ofNullable(rows.get(id)).map(ReviewRound::restore);
    }

    @Override
    public List<ReviewRound> findByStatus(ReviewStatus status) {
        return rows.values().stream().filter(d -> d.status() == status).map(ReviewRound::restore).toList();
    }

    @Override
    public List<ReviewRound> findByQuestion(UUID questionId) {
        return rows.values().stream().filter(d -> d.question().questionId().equals(questionId))
                .sorted(Comparator.comparingInt(ReviewRound.Data::round)).map(ReviewRound::restore).toList();
    }

    @Override
    public List<ReviewRound> findInProgressFor(UUID reviewerId) {
        return rows.values().stream().map(ReviewRound::restore)
                .filter(r -> r.getStatus() == ReviewStatus.EN_CURSO && r.isAssigned(reviewerId)).toList();
    }

    @Override
    public void started(ReviewRound round, String correlationId) {
        events.add("RevisionIniciada:" + round.getRound());
    }

    @Override
    public void completed(ReviewRound round, String correlationId) {
        events.add("RevisionCompletada:" + round.getStatus());
    }

    @Override
    public void record(AuditEntry entry) {
        audit.add(entry);
    }

    @Override
    public List<AuditEntry> entriesOf(UUID reviewId) {
        return audit.stream().filter(a -> a.reviewId().equals(reviewId)).toList();
    }

    @Override
    public boolean markProcessed(UUID eventId, String eventType) {
        return processed.add(eventId);
    }
}
