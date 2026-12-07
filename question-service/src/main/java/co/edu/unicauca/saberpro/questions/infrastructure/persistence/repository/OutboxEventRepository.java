package co.edu.unicauca.saberpro.questions.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.questions.infrastructure.persistence.entity.OutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    @Query("SELECT e FROM OutboxEvent e WHERE e.publishedAt IS NULL ORDER BY e.createdAt ASC")
    List<OutboxEvent> findPending(Pageable pageable);

    long countByPublishedAtIsNull();
}
