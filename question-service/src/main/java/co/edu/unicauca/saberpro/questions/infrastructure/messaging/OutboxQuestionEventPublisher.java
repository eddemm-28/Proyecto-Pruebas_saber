package co.edu.unicauca.saberpro.questions.infrastructure.messaging;

import co.edu.unicauca.saberpro.events.EventEnvelope;
import co.edu.unicauca.saberpro.events.EventTopology;
import co.edu.unicauca.saberpro.events.EventTypes;
import co.edu.unicauca.saberpro.events.messaging.EventSerializer;
import co.edu.unicauca.saberpro.events.payload.PreguntaArchivadaEvent;
import co.edu.unicauca.saberpro.events.payload.PreguntaEnviadaARevisionEvent;
import co.edu.unicauca.saberpro.events.payload.PreguntaPublicadaEvent;
import co.edu.unicauca.saberpro.questions.application.port.out.QuestionEventPublisher;
import co.edu.unicauca.saberpro.questions.domain.model.Question;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.OutboxEvent;
import co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository.OutboxEventRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Adaptador del puerto {@link QuestionEventPublisher}: arma el sobre del evento y lo deja en el
 * outbox. Exige una transacción activa, la del cambio de estado; {@link OutboxRelay} lo envía.
 */
@Component
public class OutboxQuestionEventPublisher implements QuestionEventPublisher {

    static final String PRODUCER = "question-service";

    private final OutboxEventRepository outbox;
    private final EventSerializer serializer;

    public OutboxQuestionEventPublisher(OutboxEventRepository outbox, EventSerializer serializer) {
        this.outbox = outbox;
        this.serializer = serializer;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void submittedForReview(Question q, String correlationId) {
        PreguntaEnviadaARevisionEvent payload = new PreguntaEnviadaARevisionEvent(
                q.getId(), q.getCode(), q.getVersion(), q.getAuthorId(), q.getAuthorLogin(), q.getTitle(),
                q.getType().name(), q.getContext(), q.getStatement(),
                q.getOptions().stream().map(o -> new PreguntaEnviadaARevisionEvent.OptionPayload(o.label(), o.text())).toList(),
                q.getCorrectOption(), q.getJustification(), q.getCompetence(), q.getTopic(), q.getSubtopic(),
                q.getDifficulty().name(), q.getUpdatedAt() == null ? Instant.now() : q.getUpdatedAt());
        enqueue(q.getId(), EventTopology.RK_QUESTION_SUBMITTED,
                EventEnvelope.of(UUID.randomUUID(), EventTypes.PREGUNTA_ENVIADA_A_REVISION, PRODUCER, correlationId, payload));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void published(Question q, String correlationId) {
        PreguntaPublicadaEvent payload = new PreguntaPublicadaEvent(
                q.getId(), q.getCode(), q.getVersion(), q.getType().name(), q.getContext(), q.getStatement(),
                q.getOptions().stream().map(o -> new PreguntaPublicadaEvent.OptionPayload(o.label(), o.text())).toList(),
                q.getCorrectOption(), q.getJustification(), q.getCompetence(), q.getTopic(), q.getSubtopic(),
                q.getDifficulty().name(), q.getPublishedAt());
        enqueue(q.getId(), EventTopology.RK_QUESTION_PUBLISHED,
                EventEnvelope.of(UUID.randomUUID(), EventTypes.PREGUNTA_PUBLICADA, PRODUCER, correlationId, payload));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void archived(Question q, String archivedBy, String correlationId) {
        PreguntaArchivadaEvent payload = new PreguntaArchivadaEvent(q.getId(), q.getVersion(), q.getArchivedAt(), archivedBy);
        enqueue(q.getId(), EventTopology.RK_QUESTION_ARCHIVED,
                EventEnvelope.of(UUID.randomUUID(), EventTypes.PREGUNTA_ARCHIVADA, PRODUCER, correlationId, payload));
    }

    private void enqueue(UUID aggregateId, String routingKey, EventEnvelope<?> envelope) {
        outbox.save(new OutboxEvent(envelope.eventId(), aggregateId, envelope.eventType(), routingKey,
                serializer.toJson(envelope)));
    }
}
