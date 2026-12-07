package co.edu.unicauca.saberpro.reviews.application.port.out;

import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewRepository {

    ReviewRound save(ReviewRound round);

    Optional<ReviewRound> findById(UUID id);

    List<ReviewRound> findByStatus(ReviewStatus status);

    /** Rondas de una pregunta ordenadas por número de ronda. */
    List<ReviewRound> findByQuestion(UUID questionId);

    /** Rondas en curso donde el revisor está asignado. */
    List<ReviewRound> findInProgressFor(UUID reviewerId);
}
