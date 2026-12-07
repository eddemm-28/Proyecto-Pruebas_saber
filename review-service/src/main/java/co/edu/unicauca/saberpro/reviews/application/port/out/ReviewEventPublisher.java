package co.edu.unicauca.saberpro.reviews.application.port.out;

import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;

/** Eventos hacia el question-service. El adaptador los deja en el outbox. */
public interface ReviewEventPublisher {

    void started(ReviewRound round, String correlationId);

    void completed(ReviewRound round, String correlationId);
}
