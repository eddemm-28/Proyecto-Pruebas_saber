package co.edu.unicauca.saberpro.questions.application.port.out;

import co.edu.unicauca.saberpro.questions.domain.model.Question;

/**
 * Eventos de integración que salen del banco de preguntas. El adaptador los deja en el outbox,
 * dentro de la misma transacción del cambio de estado.
 */
public interface QuestionEventPublisher {

    void submittedForReview(Question question, String correlationId);

    void published(Question question, String correlationId);

    void archived(Question question, String archivedBy, String correlationId);
}
