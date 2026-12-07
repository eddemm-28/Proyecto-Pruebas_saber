package co.edu.unicauca.saberpro.questions.application.port.out;

import java.util.UUID;

/** Idempotencia de los consumidores: la entrega de RabbitMQ es at-least-once. */
public interface ProcessedEventStore {

    /** @return {@code true} si el evento era nuevo y quedó marcado como procesado */
    boolean markProcessed(UUID eventId, String eventType);
}
