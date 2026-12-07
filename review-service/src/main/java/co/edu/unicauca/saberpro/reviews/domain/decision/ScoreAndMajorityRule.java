package co.edu.unicauca.saberpro.reviews.domain.decision;

import java.util.Locale;
import java.util.Optional;

/** 3. Si el promedio llega al umbral y la mayoría aprueba, se aprueba. */
public class ScoreAndMajorityRule extends DecisionRule {

    private final double threshold;

    public ScoreAndMajorityRule(double threshold) {
        this.threshold = threshold;
    }

    @Override
    protected Optional<Decision> evaluate(RoundResult r) {
        double avg = r.averageScore();
        boolean majority = r.approvals() * 2 > r.evaluations().size();
        if (avg >= threshold && majority) {
            return Optional.of(new Decision(DecisionOutcome.APROBADA,
                    String.format(Locale.ROOT, "Promedio %.2f y %d de %d revisores a favor", avg, r.approvals(),
                            r.evaluations().size()), name(), avg));
        }
        return Optional.empty();
    }

    @Override
    public String name() {
        return "PUNTAJE_Y_MAYORIA";
    }
}
