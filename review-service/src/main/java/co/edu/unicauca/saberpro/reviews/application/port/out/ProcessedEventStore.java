package co.edu.unicauca.saberpro.reviews.application.port.out;

import java.util.UUID;

public interface ProcessedEventStore {

    /** @return {@code true} si el evento era nuevo y quedó marcado */
    boolean markProcessed(UUID eventId, String eventType);
}
