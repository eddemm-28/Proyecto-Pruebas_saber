package co.edu.unicauca.saberpro.reviews.infrastructure.persistence.repository;

import co.edu.unicauca.saberpro.reviews.infrastructure.persistence.entity.ReviewRoundEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ReviewRoundJpaRepository extends JpaRepository<ReviewRoundEntity, UUID> {

    List<ReviewRoundEntity> findByStatusOrderByCreatedAtAsc(String status);

    List<ReviewRoundEntity> findByQuestionIdOrderByRoundAsc(UUID questionId);

    @Query("SELECT DISTINCT r FROM ReviewRoundEntity r JOIN r.assignments a "
            + "WHERE r.status = 'EN_CURSO' AND a.reviewerId = :reviewerId ORDER BY r.startedAt ASC")
    List<ReviewRoundEntity> findInProgressFor(@Param("reviewerId") UUID reviewerId);
}
