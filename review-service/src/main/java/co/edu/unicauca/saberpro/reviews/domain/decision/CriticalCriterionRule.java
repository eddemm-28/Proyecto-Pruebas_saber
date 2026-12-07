package co.edu.unicauca.saberpro.reviews.domain.decision;

import java.util.Optional;

/** 1. Si algún revisor reprobó un criterio crítico o dejó una observación crítica, se rechaza. */
public class CriticalCriterionRule extends DecisionRule {

    @Override
    protected Optional<Decision> evaluate(RoundResult r) {
        boolean failed = r.evaluations().stream().anyMatch(e -> e.failsCriticalCriterion(r.form()));
        if (failed || r.anyCriticalObservation()) {
            String detail = r.observationSummary();
            return Optional.of(new Decision(DecisionOutcome.RECHAZADA,
                    "Incumple un criterio crítico" + (detail.isBlank() ? "" : ": " + detail), name(), r.averageScore()));
        }
        return Optional.empty();
    }

    @Override
    public String name() {
        return "CRITERIO_CRITICO";
    }
}
