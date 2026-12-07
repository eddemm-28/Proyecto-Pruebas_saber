package co.edu.unicauca.saberpro.reviews.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity.AuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuditJpaRepository extends JpaRepository<AuditEntity, Long> {

    List<AuditEntity> findByReviewIdOrderByAtAscIdAsc(UUID reviewId);
}
