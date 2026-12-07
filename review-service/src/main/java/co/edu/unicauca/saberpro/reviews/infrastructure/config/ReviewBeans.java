package co.edu.unicauca.saberpro.reviews.infrastructure.config;

import co.edu.unicauca.saberpro.events.EventTopology;
import co.edu.unicauca.saberpro.events.rabbit.CommonRabbitConfiguration;
import co.edu.unicauca.saberpro.reviews.application.port.in.ReviewUseCases;
import co.edu.unicauca.saberpro.reviews.application.port.in.SubmissionSync;
import co.edu.unicauca.saberpro.reviews.application.port.out.ProcessedEventStore;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewAuditLog;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewEventPublisher;
import co.edu.unicauca.saberpro.reviews.application.port.out.ReviewRepository;
import co.edu.unicauca.saberpro.reviews.application.service.AuditingReviewUseCases;
import co.edu.unicauca.saberpro.reviews.application.service.ReviewService;
import co.edu.unicauca.saberpro.reviews.application.service.SubmissionService;
import co.edu.unicauca.saberpro.reviews.domain.decision.DecisionChain;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForms;
import co.edu.unicauca.saberpro.reviews.domain.model.ReviewPolicy;
import org.springframework.amqp.core.Declarables;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;

/**
 * Composición del hexágono. El orden de los envoltorios importa: primero el Decorator de
 * auditoría y por fuera la transacción, para que servicio y bitácora queden en la misma.
 */
@Configuration
public class ReviewBeans {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    ReviewPolicy reviewPolicy(ReviewProperties props) {
        return new ReviewPolicy(props.minReviewers(), props.maxReviewers(), props.approvalThreshold());
    }

    @Bean
    ReviewUseCases reviewUseCases(ReviewRepository reviews, ReviewEventPublisher events, ReviewAuditLog audit,
                                  ReviewPolicy policy, Clock clock, PlatformTransactionManager tx) {
        ReviewService service = new ReviewService(reviews, events, audit, EvaluationForms.standard(),
                DecisionChain.standard(policy.approvalThreshold()), policy, clock);
        ReviewUseCases audited = new AuditingReviewUseCases(service, audit, clock);
        return TransactionalPorts.wrap(ReviewUseCases.class, audited, tx);
    }

    @Bean
    SubmissionSync submissionSync(ReviewRepository reviews, ProcessedEventStore processed, Clock clock,
                                  PlatformTransactionManager tx) {
        return TransactionalPorts.wrap(SubmissionSync.class, new SubmissionService(reviews, processed, clock), tx);
    }

    @Bean
    Declarables questionSubmittedQueue() {
        return CommonRabbitConfiguration.durableQueueWithDeadLetter(
                EventTopology.Q_REVIEW_QUESTION_SUBMITTED, EventTopology.RK_QUESTION_SUBMITTED);
    }
}
