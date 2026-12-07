package co.edu.unicauca.saberpro.reviews.application.dto;

import java.time.Instant;
import java.util.UUID;

/** Una línea de la bitácora de revisión: quién hizo qué y cuándo. */
public record AuditEntry(UUID reviewId, String action, String actorLogin, String detail, Instant at) {
}
