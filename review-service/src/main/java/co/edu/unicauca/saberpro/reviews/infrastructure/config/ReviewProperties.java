package co.edu.unicauca.saberpro.reviews.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Parámetros de la revisión por pares (review.* en application.yml). */
@ConfigurationProperties("review")
public record ReviewProperties(Integer minReviewers, Integer maxReviewers, Double approvalThreshold) {

    public ReviewProperties {
        minReviewers = minReviewers == null ? 2 : minReviewers;
        maxReviewers = maxReviewers == null ? 3 : maxReviewers;
        approvalThreshold = approvalThreshold == null ? 3.5 : approvalThreshold;
    }
}
