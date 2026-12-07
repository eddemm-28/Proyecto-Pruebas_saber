package co.edu.unicauca.saberpro.reviews.infrastructure.messaging;

import co.edu.unicauca.saberpro.events.EventEnvelope;
import co.edu.unicauca.saberpro.events.EventTopology;
import co.edu.unicauca.saberpro.events.EventTypes;
import co.edu.unicauca.saberpro.events.messaging.EventSerializer;
import co.edu.unicauca.saberpro.events.payload.RevisionCompletadaEvent;
import co.edu.unicauca.saberpro.events.payload.RevisionIniciadaEvent;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewEventPublisher;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity.OutboxEventEntity;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.repository.OutboxEventJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/** Escribe RevisionIniciada y RevisionCompletada en el outbox, en la transacción del caso de uso. */
@Component
public class OutboxReviewEventPublisher implements ReviewEventPublisher {

    static final String PRODUCER = "review-service";

    private final OutboxEventJpaRepository outbox;
    private final EventSerializer serializer;

    public OutboxReviewEventPublisher(OutboxEventJpaRepository outbox, EventSerializer serializer) {
        this.outbox = outbox;
        this.serializer = serializer;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void started(ReviewRound r, String correlationId) {
        RevisionIniciadaEvent payload = new RevisionIniciadaEvent(r.getId(), r.getQuestion().questionId(),
                r.getRound(), r.reviewerLogins(), r.getAssignedBy(), r.getStartedAt());
        enqueue(r, EventTopology.RK_REVIEW_STARTED,
                EventEnvelope.of(UUID.randomUUID(), EventTypes.REVISION_INICIADA, PRODUCER, correlationId, payload));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void completed(ReviewRound r, String correlationId) {
        String decision = r.getStatus() == ReviewStatus.APROBADA
                ? RevisionCompletadaEvent.APROBADA : RevisionCompletadaEvent.RECHAZADA;
        RevisionCompletadaEvent payload = new RevisionCompletadaEvent(r.getId(), r.getQuestion().questionId(),
                r.getRound(), decision, r.getDecisionReason(), r.getAverageScore(), r.getDecidedBy(), r.getDecidedAt());
        enqueue(r, EventTopology.RK_REVIEW_COMPLETED,
                EventEnvelope.of(UUID.randomUUID(), EventTypes.REVISION_COMPLETADA, PRODUCER, correlationId, payload));
    }

    private void enqueue(ReviewRound r, String routingKey, EventEnvelope<?> envelope) {
        OutboxEventEntity e = new OutboxEventEntity();
        e.id = envelope.eventId();
        e.aggregateId = r.getId();
        e.eventType = envelope.eventType();
        e.routingKey = routingKey;
        e.payload = serializer.toJson(envelope);
        e.createdAt = Instant.now();
        outbox.save(e);
    }
}
