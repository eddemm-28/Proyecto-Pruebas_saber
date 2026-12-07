package co.edu.unicauca.saberpro.questions.infrastructure.messaging;

import co.edu.unicauca.saberpro.events.EventEnvelope;
import co.edu.unicauca.saberpro.events.EventTopology;
import co.edu.unicauca.saberpro.events.EventTypes;
import co.edu.unicauca.saberpro.events.messaging.EventHandler;
import co.edu.unicauca.saberpro.events.payload.RevisionCompletadaEvent;
import co.edu.unicauca.saberpro.events.payload.RevisionIniciadaEvent;
import co.edu.unicauca.saberpro.events.rabbit.RabbitEventDispatcher;
import co.edu.unicauca.saberpro.questions.application.port.in.ReviewOutcomeSync;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Adaptador de entrada de RabbitMQ para los eventos del review-service (HU05). Traduce el
 * evento y llama al puerto {@link ReviewOutcomeSync}; no tiene lógica de negocio.
 */
@Component
public class ReviewEventsListener {

    private static final Logger log = LoggerFactory.getLogger(ReviewEventsListener.class);

    private final RabbitEventDispatcher dispatcher;
    private final EventHandler<RevisionIniciadaEvent> startedHandler;
    private final EventHandler<RevisionCompletadaEvent> completedHandler;

    public ReviewEventsListener(RabbitEventDispatcher dispatcher, ReviewOutcomeSync sync) {
        this.dispatcher = dispatcher;
        this.startedHandler = new StartedHandler(sync);
        this.completedHandler = new CompletedHandler(sync);
    }

    @RabbitListener(queues = EventTopology.Q_QUESTIONS_REVIEW_STARTED)
    public void onReviewStarted(Message message) {
        dispatcher.dispatch(message, startedHandler);
    }

    @RabbitListener(queues = EventTopology.Q_QUESTIONS_REVIEW_COMPLETED)
    public void onReviewCompleted(Message message) {
        dispatcher.dispatch(message, completedHandler);
    }

    record StartedHandler(ReviewOutcomeSync sync) implements EventHandler<RevisionIniciadaEvent> {
        @Override public String eventType() { return EventTypes.REVISION_INICIADA; }
        @Override public Class<RevisionIniciadaEvent> payloadType() { return RevisionIniciadaEvent.class; }

        @Override
        public void handle(EventEnvelope<RevisionIniciadaEvent> envelope) {
            RevisionIniciadaEvent p = envelope.payload();
            boolean applied = sync.onReviewStarted(envelope.eventId(), p.questionId(), p.round(), p.assignedBy(),
                    envelope.correlationId());
            log.info("RevisionIniciada pregunta={} ronda={}: {}", p.questionId(), p.round(),
                    applied ? "pasa a En revisión" : "ignorado");
        }
    }

    record CompletedHandler(ReviewOutcomeSync sync) implements EventHandler<RevisionCompletadaEvent> {
        @Override public String eventType() { return EventTypes.REVISION_COMPLETADA; }
        @Override public Class<RevisionCompletadaEvent> payloadType() { return RevisionCompletadaEvent.class; }

        @Override
        public void handle(EventEnvelope<RevisionCompletadaEvent> envelope) {
            RevisionCompletadaEvent p = envelope.payload();
            boolean applied = sync.onReviewCompleted(envelope.eventId(), p.questionId(), p.approved(), p.reason(),
                    p.decidedBy(), envelope.correlationId());
            log.info("RevisionCompletada pregunta={} decision={}: {}", p.questionId(), p.decision(),
                    applied ? "aplicada" : "ignorado");
        }
    }
}
