package co.edu.unicauca.saberpro.reviews.domain.model;

import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Formulario diligenciado por un revisor (RF-17 y RF-18).
 *
 * @param scores puntaje de 1 a 5 por código de criterio
 */
public record Evaluation(Map<String, Integer> scores, Verdict verdict, List<Observation> observations,
                         Instant submittedAt) {

    public Evaluation {
        scores = Map.copyOf(scores);
        observations = observations == null ? List.of() : List.copyOf(observations);
    }

    public double average() {
        return scores.values().stream().mapToInt(Integer::intValue).average().orElse(0);
    }

    /** Un criterio crítico con puntaje de 2 o menos se considera incumplido. */
    public boolean failsCriticalCriterion(EvaluationForm form) {
        return form.criteria().stream()
                .filter(c -> c.critical())
                .anyMatch(c -> scores.getOrDefault(c.code(), 0) <= EvaluationForm.CRITICAL_FAIL_SCORE);
    }

    public boolean hasCriticalObservation() {
        return observations.stream().anyMatch(o -> o.severity() == Observation.Severity.CRITICA);
    }
}
