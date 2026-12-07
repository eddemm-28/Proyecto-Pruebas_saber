package co.edu.unicauca.saberpro.reviews.application.service;

import co.edu.unicauca.saberpro.reviews.application.port.in.SubmissionSync;
import co.edu.unicauca.saberpro.reviews.application.port.out.ProcessedEventStore;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewRepository;
import co.edu.unicauca.saberpro.reviews.domain.model.QuestionSnapshot;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewRound;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Abre una ronda cada vez que el autor envía (o reenvía) una pregunta a revisión. La ronda nueva
 * lleva el número siguiente a la última, así se arma el historial de RF-19.
 */
public class SubmissionService implements SubmissionSync {

    private final ReviewRepository reviews;
    private final ProcessedEventStore processed;
    private final Clock clock;

    public SubmissionService(ReviewRepository reviews, ProcessedEventStore processed, Clock clock) {
        this.reviews = reviews;
        this.processed = processed;
        this.clock = clock;
    }

    @Override
    public boolean onQuestionSubmitted(UUID eventId, QuestionSnapshot question) {
        if (!processed.markProcessed(eventId, "PreguntaEnviadaARevision")) {
            return false;
        }
        List<ReviewRound> previous = reviews.findByQuestion(question.questionId());
        if (previous.stream().anyMatch(r -> !r.getStatus().isClosed())) {
            // ya hay una ronda abierta: un reenvío duplicado no debe abrir otra
            return false;
        }
        int round = previous.stream().mapToInt(ReviewRound::getRound).max().orElse(0) + 1;
        reviews.save(ReviewRound.open(question, round, clock.instant()));
        return true;
    }
}
