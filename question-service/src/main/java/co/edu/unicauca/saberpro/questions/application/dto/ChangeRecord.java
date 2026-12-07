package co.edu.unicauca.saberpro.questions.application.dto;

import java.time.Instant;

/** RF-29: un cambio de un campo. */
public record ChangeRecord(Long id, String field, String oldValue, String newValue, String changedBy, Instant changedAt) {
}
