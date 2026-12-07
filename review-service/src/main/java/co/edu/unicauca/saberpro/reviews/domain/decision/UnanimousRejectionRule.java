package co.edu.unicauca.saberpro.reviews.domain.decision;

import java.util.Optional;

/** 2. Si todos los revisores recomiendan rechazar, se rechaza. */
public class UnanimousRejectionRule extends DecisionRule {

    @Override
    protected Optional<Decision> evaluate(RoundResult r) {
        if (!r.evaluations().isEmpty() && r.approvals() == 0) {
            String detail = r.observationSummary();
            return Optional.of(new Decision(DecisionOutcome.RECHAZADA,
                    "Todos los revisores la rechazaron" + (detail.isBlank() ? "" : ": " + detail), name(),
                    r.averageScore()));
        }
        return Optional.empty();
    }

    @Override
    public String name() {
        return "RECHAZO_UNANIME";
    }
}
