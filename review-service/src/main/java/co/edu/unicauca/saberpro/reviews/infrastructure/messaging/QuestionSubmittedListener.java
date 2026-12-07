package co.edu.unicauca.saberpro.reviews.infrastructure.messaging;

import co.edu.unicauca.saberpro.events.EventEnvelope;
import co.edu.unicauca.saberpro.events.EventTopology;
import co.edu.unicauca.saberpro.events.EventTypes;
import co.edu.unicauca.saberpro.events.messaging.EventHandler;
import co.edu.unicauca.saberpro.events.payload.PreguntaEnviadaARevisionEvent;
import co.edu.unicauca.saberpro.events.rabbit.RabbitEventDispatcher;
import co.edu.unicauca.saberpro.reviews.application.port.in.SubmissionSync;
import co.edu.unicauca.saberpro.reviews.domain.model.QuestionSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: cada pregunta enviada a revisión abre una ronda nueva. */
@Component
public class QuestionSubmittedListener {

    private static final Logger log = LoggerFactory.getLogger(QuestionSubmittedListener.class);

    private final RabbitEventDispatcher dispatcher;
    private final EventHandler<PreguntaEnviadaARevisionEvent> handler;

    public QuestionSubmittedListener(RabbitEventDispatcher dispatcher, SubmissionSync sync) {
        this.dispatcher = dispatcher;
        this.handler = new SubmittedHandler(sync);
    }

    @RabbitListener(queues = EventTopology.Q_REVIEW_QUESTION_SUBMITTED)
    public void onQuestionSubmitted(Message message) {
        dispatcher.dispatch(message, handler);
    }

    record SubmittedHandler(SubmissionSync sync) implements EventHandler<PreguntaEnviadaARevisionEvent> {
        @Override public String eventType() { return EventTypes.PREGUNTA_ENVIADA_A_REVISION; }
        @Override public Class<PreguntaEnviadaARevisionEvent> payloadType() { return PreguntaEnviadaARevisionEvent.class; }

        @Override
        public void handle(EventEnvelope<PreguntaEnviadaARevisionEvent> envelope) {
            PreguntaEnviadaARevisionEvent p = envelope.payload();
            QuestionSnapshot snapshot = new QuestionSnapshot(p.questionId(), p.code(), p.version(), p.authorId(),
                    p.authorLogin(), p.title(), p.type(), p.context(), p.statement(),
                    p.options().stream().map(o -> new QuestionSnapshot.Option(o.label(), o.text())).toList(),
                    p.correctOption(), p.justification(), p.competence(), p.topic(), p.subtopic(), p.difficulty());
            boolean opened = sync.onQuestionSubmitted(envelope.eventId(), snapshot);
            log.info("PreguntaEnviadaARevision {}: {}", p.code(), opened ? "ronda abierta" : "ignorado");
        }
    }
}
