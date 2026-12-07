package co.edu.unicauca.saberpro.questions.application.port.in;

import java.util.UUID;

/**
 * Puerto de entrada para lo que decide el review-service. Lo llama el listener de RabbitMQ.
 * Los métodos devuelven {@code false} cuando el evento ya se había procesado o ya no aplica.
 */
public interface ReviewOutcomeSync {

    boolean onReviewStarted(UUID eventId, UUID questionId, int round, String assignedBy, String correlationId);

    boolean onReviewCompleted(UUID eventId, UUID questionId, boolean approved, String reason, String decidedBy,
                              String correlationId);
}
