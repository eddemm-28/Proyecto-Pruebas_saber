package co.edu.unicauca.saberpro.reviews.domain.decision;

import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.model.Evaluation;
import co.edu.unicauca.saberpro.reviews.domain.model.Verdict;

import java.util.List;
import java.util.stream.Collectors;

/** Lo que reciben las reglas: el formulario y las evaluaciones de la ronda. */
public record RoundResult(EvaluationForm form, List<Evaluation> evaluations) {

    public RoundResult {
        evaluations = List.copyOf(evaluations);
    }

    public double averageScore() {
        return evaluations.stream().mapToDouble(Evaluation::average).average().orElse(0);
    }

    public long approvals() {
        return evaluations.stream().filter(e -> e.verdict() == Verdict.APRUEBA).count();
    }

    /** Observaciones de todos los revisores, para mandarle al autor un resumen. */
    public String observationSummary() {
        return evaluations.stream()
                .flatMap(e -> e.observations().stream())
                .sorted((a, b) -> b.severity().compareTo(a.severity()))
                .map(o -> "[" + o.field() + "] " + o.text())
                .limit(5)
                .collect(Collectors.joining(" | "));
    }

    boolean anyCriticalObservation() {
        return evaluations.stream().anyMatch(Evaluation::hasCriticalObservation);
    }
}
