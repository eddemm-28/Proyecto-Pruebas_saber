package co.edu.unicauca.saberpro.reviews.infrastructure.persistence;

import co.edu.unicauca.saberpro.reviews.application.port.out.ProcessedEventStore;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity.ProcessedEventEntity;
import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.repository.ProcessedEventJpaRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ProcessedEventAdapter implements ProcessedEventStore {

    private final ProcessedEventJpaRepository jpa;

    public ProcessedEventAdapter(ProcessedEventJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public boolean markProcessed(UUID eventId, String eventType) {
        if (jpa.existsById(eventId)) {
            return false;
        }
        jpa.save(new ProcessedEventEntity(eventId, eventType));
        return true;
    }
}
